# Image Studio

Working Java implementation of portfolio Project 6, with a browser frontend served by Spring Boot.

## Run

Requires JDK 21 or newer. Verified here with JDK 25.0.1 on macOS. Open a terminal in this directory:

```sh
./mvnw -B verify
./run.sh
```

Then open http://127.0.0.1:8086. `Ctrl-C` stops the server. The packaged JAR can be launched directly with `java -jar target/image-studio-1.0.0.jar`. Maven Wrapper downloads Maven and dependencies on first build; after building, normal operation is offline. The app binds only to localhost.

## Use

Choose multiple PNG/JPEG images, set maximum bounds, output format, background and 1–4 workers, then process. Results show completed/skipped/failed files with individual downloads and a JSON report. Use `examples/sample.png` and `examples/corrupt.png` for a mixed demonstration. Images never upscale. JPEG transparency is composited on the selected background. EXIF orientations 1–8 are applied. Original client files are never changed.

`POST /api/batches` accepts multipart `files`, `width`, `height`, `format` (png/jpg), `workers` and `background` (#RRGGBB). Response contains batch ID, elapsed milliseconds and ordered per-file results. Outputs live in `data/batches/{id}` and are downloaded at `/api/files/{id}/{name}`. No existing output is overwritten. Duplicate output names in a batch are skipped. Complete temporary files are exclusively linked into place; this requires a filesystem supporting hard links, and an unsupported operation becomes a per-file failure.

Limits: 100 files, 25 MB/file, 200 MB/request, 20 megapixels/input, bounds up to 8000 pixels. Metadata is stripped after applying orientation; animation is not preserved. PNG/JPEG are the tested formats. Processing is synchronous per request with a bounded worker queue. Outputs remain on disk until manually removed with the server stopped; no auto cleanup, resume or ZIP download is implemented. Interruptions may leave a staging directory, but published outputs are complete and inputs on your computer remain unchanged.

## Verification and maintenance

`./mvnw verify` executes the committed JUnit tests and creates a packaged JAR. Reports are in `target/surefire-reports`. Keep runtime data out of Git. Review dependency versions and licenses before publishing. A repository license and remote publication remain owner decisions. See `COMPLETION_REPORT.md` for actual evidence and limitations. The original master handbook is retained as the instruction reference.
