package dev.portfolio.images;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockMultipartFile;
import java.awt.*;
import java.awt.image.*;
import javax.imageio.ImageIO;
import java.io.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class ImageControllerTest {
 MockMultipartFile image(String name)throws Exception{BufferedImage im=new BufferedImage(400,200,BufferedImage.TYPE_INT_ARGB);ByteArrayOutputStream b=new ByteArrayOutputStream();ImageIO.write(im,"png",b);return new MockMultipartFile("files",name,"image/png",b.toByteArray());}
 @Test void mixedBatchAndCollision()throws Exception{
  var c=new ImageController();var b=c.process(java.util.List.of(image("a.png"),image("a.jpg"),new MockMultipartFile("files","bad.png","image/png","bad".getBytes())),100,100,"jpg",2,"#ffffff");
  assertEquals("success",b.results().get(0).status());assertEquals(100,b.results().get(0).width());assertEquals(50,b.results().get(0).height());assertEquals("skipped",b.results().get(1).status());assertEquals("failed",b.results().get(2).status());
  var data=c.download(b.id(),"a.jpg").getBody();var im=ImageIO.read(new ByteArrayInputStream(data));assertTrue((im.getRGB(0,0)&0xffffff)>0xf0f0f0);
 }
 @Test void serialAndParallelMatch()throws Exception{
  var c=new ImageController();var a=c.process(java.util.List.of(image("a.png")),100,100,"png",1,"#ffffff");var b=c.process(java.util.List.of(image("a.png")),100,100,"png",4,"#ffffff");assertArrayEquals(c.download(a.id(),"a.png").getBody(),c.download(b.id(),"a.png").getBody());
 }
 @Test void orientationCoordinates(){var src=new BufferedImage(4,2,BufferedImage.TYPE_INT_RGB);src.setRGB(0,0,Color.RED.getRGB());var dst=ImageController.orient(src,6);assertEquals(2,dst.getWidth());assertEquals(4,dst.getHeight());assertEquals(Color.RED.getRGB(),dst.getRGB(1,0));}
}
