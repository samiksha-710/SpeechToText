<%@ page language="java" contentType="text/html; charset=UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>Extracted Subtitles</title>
    <style>
        body {
            margin: 0;
            padding: 0;
            background-image: url('speech.png');
            background-size: 200%;
            background-position: left center;
            background-repeat: no-repeat;
            background-attachment: fixed;
            font-family: Arial, sans-serif;
            color: white;
            text-align: center;
        }

        h2 {
            margin-top: 50px;
            font-size: 2em;
            text-shadow: 2px 2px 4px #000;
        }

        pre {
            background-color: rgba(255, 192, 203, 0.85); /* pink background */
            padding: 20px;
            width: 80%;
            margin: 30px auto;
            border-radius: 10px;
            font-size: 1.1em;
            line-height: 1.5em;
            overflow-x: auto;
            white-space: pre-wrap;
            color: #000;
        }

        .button {
            margin-top: 20px;
            display: inline-block;
            padding: 12px 25px;
            background-color: #ff69b4;
            color: white;
            text-decoration: none;
            border-radius: 30px;
            font-weight: bold;
            transition: background-color 0.3s;
            box-shadow: 0 4px 8px rgba(0,0,0,0.3);
        }

        .button:hover {
            background-color: #ff1493;
        }

        .flower {
            position: fixed;
            top: -50px;
            animation: fall 8s linear infinite;
            opacity: 0.8;
            z-index: 100;
        }

        @keyframes fall {
            0% {
                transform: translateY(0) rotate(0deg);
            }
            100% {
                transform: translateY(100vh) rotate(360deg);
            }
        }
    </style>
</head>
<body>
    <h2>Subtitles for: <%= request.getAttribute("filename") != null ? request.getAttribute("filename") : "Unknown file" %></h2>
    
    <pre><%= request.getAttribute("subtitles") != null ? request.getAttribute("subtitles") : "No subtitles extracted." %></pre>

    <a href="index.html" class="button">Upload Another</a>

    <!-- Falling Stars -->
    <script>
        function createStar() {
            const star = document.createElement("img");
            star.src = "star.png"; // Replace with your star image
            star.classList.add("flower");
            star.style.left = Math.random() * window.innerWidth + "px";
            star.style.width = (20 + Math.random() * 30) + "px"; // 20 to 50px
            document.body.appendChild(star);

            setTimeout(() => {
                star.remove();
            }, 8000);
        }

        window.onload = function () {
            for (let i = 0; i < 20; i++) {
                setTimeout(createStar, i * 300);
            }
        };
    </script>
</body>
</html>
