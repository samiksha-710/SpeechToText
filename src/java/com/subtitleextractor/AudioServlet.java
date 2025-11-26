package com.subtitleextractor;

import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.json.JSONObject;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.nio.file.Paths;
import java.util.UUID;

@WebServlet("/AudioServlet")
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 50 * 1024 * 1024,
    maxRequestSize = 60 * 1024 * 1024
)
public class AudioServlet extends HttpServlet {

    private static final String MODEL_PATH = "D:\\NetBeansProjects\\SpeechToText\\web\\WEB-INF\\model\\vosk-model-small-hi-0.22";
    private static final String TEMP_DIR = System.getProperty("java.io.tmpdir");

    @Override
    public void init() throws ServletException {
        LibVosk.setLogLevel(LogLevel.INFO);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/plain; charset=UTF-8");

        PrintWriter out = response.getWriter();

        try {
            Part filePart = request.getPart("audioFile");
            if (filePart == null || filePart.getSize() == 0) {
                out.println("❌ No audio file uploaded.");
                return;
            }

            String originalFileName = Paths.get(filePart.getSubmittedFileName()).getFileName().toString();
            String uniqueID = UUID.randomUUID().toString();

            File uploadedFile = new File(TEMP_DIR, uniqueID + "_" + originalFileName);
            filePart.write(uploadedFile.getAbsolutePath());

            File wavFile = new File(TEMP_DIR, uniqueID + ".wav");

            if (!convertToWav(uploadedFile, wavFile)) {
                out.println("❌ FFmpeg conversion failed.");
                cleanupFiles(uploadedFile, wavFile);
                return;
            }

            String result = transcribeAudio(wavFile);
            if (result.isEmpty()) {
                out.println("❌ No recognizable speech found.");
            } else {
                out.println(result);
            }

            cleanupFiles(uploadedFile, wavFile);

        } catch (Exception e) {
            e.printStackTrace();
            out.println("❌ Error: " + e.getMessage());
        }
    }

    private String transcribeAudio(File wavFile) throws IOException {
        StringBuilder resultText = new StringBuilder();

        try (Model model = new Model(MODEL_PATH);
             InputStream ais = new FileInputStream(wavFile)) {

            Recognizer recognizer = new Recognizer(model, 16000);
            byte[] buffer = new byte[4096];
            int bytesRead;

            while ((bytesRead = ais.read(buffer)) >= 0) {
                recognizer.acceptWaveForm(buffer, bytesRead); // Skip partials
            }

            String finalJson = recognizer.getFinalResult();
            JSONObject jsonObject = new JSONObject(finalJson);
            String finalText = jsonObject.optString("text", "").trim();

            resultText.append(finalText);
        }

        return resultText.toString();
    }

    private boolean convertToWav(File inputFile, File outputFile) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder("ffmpeg", "-y",
                "-i", inputFile.getAbsolutePath(),
                "-ar", "16000", "-ac", "1", "-sample_fmt", "s16",
                "-f", "wav", outputFile.getAbsolutePath());
        pb.redirectErrorStream(true);
        Process process = pb.start();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println("[FFmpeg] " + line);
            }
        }

        return process.waitFor() == 0 && outputFile.exists();
    }

    private void cleanupFiles(File... files) {
        for (File f : files) {
            if (f != null && f.exists()) {
                if (f.delete()) {
                    System.out.println("Deleted temp file: " + f.getAbsolutePath());
                } else {
                    System.err.println("Failed to delete temp file: " + f.getAbsolutePath());
                }
            }
        }
    }
}
