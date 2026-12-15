from http.server import HTTPServer, BaseHTTPRequestHandler
import json
import subprocess

APPS = {
    "youtube": ["termux-open", "https://www.youtube.com/"],
    "whatsapp": ["termux-open", "https://wa.me/"],
    "chrome": ["am", "start", "-a", "android.intent.action.VIEW", "-d", "https://www.google.com/"],
    "settings": ["am", "start", "-a", "android.settings.SETTINGS"],
    "camera": ["am", "start", "-a", "android.media.action.IMAGE_CAPTURE"],
    "calculator": ["am", "start", "-a", "android.intent.action.MAIN",
                   "-c", "android.intent.category.APP_CALCULATOR"],
    "playstore": ["termux-open", "https://play.google.com/store"]
}

class SatyamAI(BaseHTTPRequestHandler):

    def send_json(self, data):
        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.end_headers()
        self.wfile.write(json.dumps(data, ensure_ascii=False).encode())

    def do_OPTIONS(self):
        self.send_response(204)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.end_headers()

    def do_POST(self):
        length = int(self.headers.get("Content-Length", 0))
        data = json.loads(self.rfile.read(length))
        message = data.get("message", "").lower()

        commands = {
            "youtube": ["youtube", "यूट्यूब"],
            "whatsapp": ["whatsapp", "व्हाट्सएप"],
            "chrome": ["chrome", "क्रोम"],
            "settings": ["settings", "setting", "सेटिंग"],
            "camera": ["camera", "कैमरा"],
            "calculator": ["calculator", "कैलकुलेटर"],
            "playstore": ["play store", "playstore", "प्ले स्टोर"]
        }

        for app, words in commands.items():
            if any(word in message for word in words):
                try:
                    subprocess.Popen(APPS[app])
                    result = app.capitalize() + " खोलने का आदेश भेज दिया।"
                except Exception as e:
                    result = "App नहीं खुला: " + str(e)
                self.send_json({"response": result})
                return

        self.send_json({"response": "आदेश समझ नहीं आया: " + message})

server = HTTPServer(("127.0.0.1", 8001), SatyamAI)
print("SATYAM AI Backend Online!")
server.serve_forever()

