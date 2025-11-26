package com.subtitleextractor;

import org.vosk.Model;
import org.vosk.Recognizer;
import org.json.JSONObject;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.nio.file.*;

@WebServlet("/VideoSubtitleServlet")
@MultipartConfig(fileSizeThreshold = 1024 * 1024 * 10,
                 maxFileSize = 1024 * 1024 * 50,
                 maxRequestSize = 1024 * 1024 * 60)
public class VideoSubtitleServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Part filePart = request.getPart("video");

        if (filePart == null || filePart.getSize() == 0) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "No file uploaded. Please upload a .mp4 video.");
            return;
        }

        String fileName = Paths.get(filePart.getSubmittedFileName()).getFileName().toString();

        if (!fileName.toLowerCase().endsWith(".mp4")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Only .mp4 video files are supported.");
            return;
        }

        File uploadsDir = new File(getServletContext().getRealPath("/") + File.separator + "uploads");
        if (!uploadsDir.exists() && !uploadsDir.mkdirs()) {
            throw new ServletException("Failed to create upload directory.");
        }

        File videoFile = new File(uploadsDir, fileName);
        try (InputStream input = filePart.getInputStream()) {
            Files.copy(input, videoFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }

        // Extract audio using ffmpeg
        String audioPath = videoFile.getAbsolutePath().replaceAll("(?i)\\.mp4$", ".wav");
        ProcessBuilder pb = new ProcessBuilder(
                "ffmpeg", "-y", "-i", videoFile.getAbsolutePath(),
                "-ar", "16000", "-ac", "1", audioPath);
        pb.redirectErrorStream(true);
        Process ffmpegProcess = pb.start();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(ffmpegProcess.getInputStream()))) {
            while (reader.readLine() != null) {} // Consume ffmpeg output
        }

        try {
            if (ffmpegProcess.waitFor() != 0) {
                throw new ServletException("FFmpeg failed to extract audio.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServletException("FFmpeg was interrupted", e);
        }

        // Load full Hindi model
        File modelDir = new File(getServletContext().getRealPath("/WEB-INF/model/vosk-model-small-hi-0.22"));
        if (!modelDir.exists() || !modelDir.isDirectory()) {
            throw new ServletException("Hindi Vosk model not found at: " + modelDir.getAbsolutePath());
        }

        StringBuilder subtitles = new StringBuilder();

        try (Model model = new Model(modelDir.getAbsolutePath());
             InputStream ais = new FileInputStream(audioPath)) {

            Recognizer recognizer = new Recognizer(model, 16000);
            byte[] buffer = new byte[4096];
            int bytesRead;

            while ((bytesRead = ais.read(buffer)) >= 0) {
                if (recognizer.acceptWaveForm(buffer, bytesRead)) {
                    String partialResult = recognizer.getResult();
                    String text = new JSONObject(partialResult).optString("text");
                    if (!text.isEmpty()) {
                        subtitles.append(text).append("\n");
                    }
                }
            }

            String finalResult = recognizer.getFinalResult();
            String finalText = new JSONObject(finalResult).optString("text");
            if (!finalText.isEmpty()) {
                subtitles.append(finalText);
            }

        } catch (Exception e) {
            throw new ServletException("Error during speech recognition", e);
        }

        // Clean up
        try {
            Files.deleteIfExists(videoFile.toPath());
            Files.deleteIfExists(Paths.get(audioPath));
        } catch (IOException e) {
            e.printStackTrace();
        }

        request.setAttribute("subtitles", subtitles.toString().trim());
        request.setAttribute("filename", fileName);
        request.getRequestDispatcher("/result.jsp").forward(request, response);
    }
}
