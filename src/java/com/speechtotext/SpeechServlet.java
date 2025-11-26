package com.speechtotext;

import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.LibVosk;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;

@WebServlet("/SpeechServlet")
public class SpeechServlet extends HttpServlet {
    

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String modelPath = getServletContext().getRealPath("/WEB-INF/model");

        Model model = new Model(modelPath);

        InputStream inputStream = request.getPart("audio").getInputStream();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int bytesRead;
        while ((bytesRead = inputStream.read(buffer)) != -1)
            baos.write(buffer, 0, bytesRead);
        byte[] audioData = baos.toByteArray();

        try (Recognizer recognizer = new Recognizer(model, 16000)) {
            recognizer.acceptWaveForm(audioData, audioData.length);
            String result = recognizer.getResult();
            response.getWriter().write(result);
        }
    }
}




