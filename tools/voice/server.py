import sys, io, wave, http.server, email.parser
sys.path.insert(0,"packages")
import vosk
model=vosk.Model("vosk-model-small-ru-0.22")
class Handler(http.server.BaseHTTPRequestHandler):
    def do_POST(self):
        try:
            n=int(self.headers["Content-Length"])
            if self.path!="/v1/audio/transcriptions" or not 0<n<1000000:raise ValueError()
            msg=email.parser.BytesParser().parsebytes(b"Content-Type: "+self.headers["Content-Type"].encode()+b"\r\n\r\n"+self.rfile.read(n))
            data=next(p.get_payload(decode=True) for p in msg.walk() if p.get_filename())
            with wave.open(io.BytesIO(data)) as w:
                if w.getnchannels()!=1 or w.getsampwidth()!=2:raise ValueError()
                r=vosk.KaldiRecognizer(model,w.getframerate())
                r.AcceptWaveform(w.readframes(w.getnframes()))
                result=r.FinalResult().encode()
            self.send_response(200)
            self.send_header("Content-Type","application/json")
            self.end_headers()
            self.wfile.write(result)
        except Exception:self.send_error(400)
http.server.HTTPServer(("127.0.0.1",18765),Handler).serve_forever()
