package dev.portfolio.images;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.exif.ExifIFD0Directory;

@RestController public class ImageController {
 private final Path root=Path.of("data/batches").toAbsolutePath();
 public record Result(String name,String status,String message,int width,int height,String download){}
 public record Batch(String id,List<Result> results,long elapsedMs,int workers){}
 @PostMapping("/api/batches") public Batch process(@RequestParam("files") List<MultipartFile> files,@RequestParam(defaultValue="1200") int width,@RequestParam(defaultValue="1200") int height,@RequestParam(defaultValue="png") String format,@RequestParam(defaultValue="2") int workers,@RequestParam(defaultValue="#ffffff") String background)throws Exception{
  if(files.isEmpty()||files.size()>100||width<1||height<1||width>8000||height>8000||workers<1||workers>4||!Set.of("png","jpg").contains(format)||!background.matches("#[a-fA-F0-9]{6}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose 1–100 images, bounds 1–8000, 1–4 workers and PNG or JPEG.");
  long start=System.nanoTime();String id=UUID.randomUUID().toString();Path out=root.resolve(id);Files.createDirectories(out);
  // Uploads are staged once; worker queue stores paths rather than image bytes.
  Path staging=out.resolve(".input");Files.createDirectories(staging);
  List<Path> inputs=new ArrayList<>();List<String> names=new ArrayList<>();
  for(int i=0;i<files.size();i++){var file=files.get(i);String name=Path.of(Optional.ofNullable(file.getOriginalFilename()).orElse("image").replace('\\','/')).getFileName().toString();names.add(name);Path input=staging.resolve(Integer.toString(i));file.transferTo(input);inputs.add(input);}
  ThreadPoolExecutor pool=new ThreadPoolExecutor(workers,workers,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(workers),(task,executor)->{try{executor.getQueue().put(task);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new RejectedExecutionException(e);}});
  List<Future<Result>> futures=new ArrayList<>();Set<String> targets=new HashSet<>();
  try{
   for(int i=0;i<inputs.size();i++){
    Path input=inputs.get(i);String name=names.get(i);String stem=name.replaceFirst("\\.[^.]*$","");String target=stem+"."+format;
    if(!targets.add(target.toLowerCase(Locale.ROOT))){futures.add(CompletableFuture.completedFuture(new Result(name,"skipped","Output filename conflicts with another image.",0,0,null)));continue;}
    futures.add(pool.submit(()->transform(input,out,target,name,width,height,format,Color.decode(background),id)));
   }
   List<Result> results=new ArrayList<>();for(var f:futures)results.add(f.get());
   return new Batch(id,results,(System.nanoTime()-start)/1000000,workers);
  }finally{pool.shutdown();pool.awaitTermination(1,TimeUnit.MINUTES);for(Path p:inputs)Files.deleteIfExists(p);Files.deleteIfExists(staging);}
 }
 Result transform(Path input,Path out,String target,String name,int maxW,int maxH,String format,Color bg,String id){
  Path temp=null;
  try{
   try(ImageInputStream stream=ImageIO.createImageInputStream(input.toFile())){
    var readers=ImageIO.getImageReaders(stream);if(!readers.hasNext())throw new IOException("Unsupported or corrupt image.");
    var reader=readers.next();try{reader.setInput(stream);long pixels=(long)reader.getWidth(0)*reader.getHeight(0);if(pixels>20000000)throw new IOException("Image exceeds the 20 megapixel safety limit.");}finally{reader.dispose();}
   }
   BufferedImage src=ImageIO.read(input.toFile());if(src==null)throw new IOException("Unsupported or corrupt image.");
   int orientation=1;try{var dir=ImageMetadataReader.readMetadata(input.toFile()).getFirstDirectoryOfType(ExifIFD0Directory.class);if(dir!=null&&dir.containsTag(ExifIFD0Directory.TAG_ORIENTATION))orientation=dir.getInt(ExifIFD0Directory.TAG_ORIENTATION);}catch(Exception ignored){}
   src=orient(src,orientation);double ratio=Math.min(1.0,Math.min((double)maxW/src.getWidth(),(double)maxH/src.getHeight()));int w=Math.max(1,(int)Math.round(src.getWidth()*ratio)),h=Math.max(1,(int)Math.round(src.getHeight()*ratio));
   BufferedImage dest=new BufferedImage(w,h,format.equals("jpg")?BufferedImage.TYPE_INT_RGB:BufferedImage.TYPE_INT_ARGB);Graphics2D g=dest.createGraphics();if(format.equals("jpg")){g.setColor(bg);g.fillRect(0,0,w,h);}g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.drawImage(src,0,0,w,h,null);g.dispose();
   temp=Files.createTempFile(out,".processing-",".tmp");if(!ImageIO.write(dest,format,temp.toFile()))throw new IOException("Output encoder unavailable.");if(ImageIO.read(temp.toFile())==null)throw new IOException("Output validation failed.");
   // Exclusive hard-link publication makes complete bytes visible without replacing an existing name.
   Path published=out.resolve(target);Files.createLink(published,temp);Files.delete(temp);temp=null;
   return new Result(name,"success","Converted successfully",w,h,"/api/files/"+id+"/"+java.net.URLEncoder.encode(target,java.nio.charset.StandardCharsets.UTF_8).replace("+","%20"));
  }catch(FileAlreadyExistsException e){return new Result(name,"skipped","Output already exists.",0,0,null);}catch(Exception e){return new Result(name,"failed",e.getMessage()==null?"Could not process image.":e.getMessage(),0,0,null);}finally{if(temp!=null)try{Files.deleteIfExists(temp);}catch(IOException ignored){}}
 }
 static BufferedImage orient(BufferedImage src,int o){
  if(o<2||o>8)return src;int w=src.getWidth(),h=src.getHeight();BufferedImage dst=new BufferedImage(o>=5?h:w,o>=5?w:h,BufferedImage.TYPE_INT_ARGB);
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){int dx=x,dy=y;switch(o){case 2:dx=w-1-x;break;case 3:dx=w-1-x;dy=h-1-y;break;case 4:dy=h-1-y;break;case 5:dx=y;dy=x;break;case 6:dx=h-1-y;dy=x;break;case 7:dx=h-1-y;dy=w-1-x;break;case 8:dx=y;dy=w-1-x;break;}dst.setRGB(dx,dy,src.getRGB(x,y));}return dst;
 }
 @GetMapping("/api/files/{id}/{name}") public ResponseEntity<byte[]> download(@PathVariable String id,@PathVariable String name)throws IOException{
  if(!id.matches("[a-f0-9-]{36}")||name.contains("/")||name.contains("\\")||name.startsWith("."))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid file.");
  Path file=root.resolve(id).resolve(name);if(!Files.isRegularFile(file))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Output not found.");
  return ResponseEntity.ok().contentType(name.endsWith(".png")?MediaType.IMAGE_PNG:MediaType.IMAGE_JPEG).header("Content-Disposition",ContentDisposition.attachment().filename(name,java.nio.charset.StandardCharsets.UTF_8).build().toString()).body(Files.readAllBytes(file));
 }
}
