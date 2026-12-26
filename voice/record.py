"""Record the Closet weather briefing for today and tomorrow with Kokoro (free, runs on GitHub's servers).
Writes <out>/<date>.mp3, <out>/<date>.json and greeting clips. Uses the same wording rules as the app."""
import json, os, subprocess, sys, urllib.request
from collections import Counter
from datetime import datetime, timezone
import numpy as np, soundfile as sf
from kokoro_onnx import Kokoro

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = sys.argv[1] if len(sys.argv) > 1 else "out"
cfg = json.load(open(os.path.join(HERE, "config.json")))
AM, PM, VOICE, NAME = cfg["leave_hour"], cfg["home_hour"], cfg.get("voice", "af_heart"), (cfg.get("name") or "").strip()
WMO = {0:'Clear',1:'Mostly clear',2:'Partly cloudy',3:'Overcast',45:'Fog',48:'Fog',51:'Light drizzle',53:'Drizzle',55:'Heavy drizzle',56:'Freezing drizzle',57:'Freezing drizzle',61:'Light rain',63:'Rain',65:'Heavy rain',66:'Freezing rain',67:'Freezing rain',71:'Light snow',73:'Snow',75:'Heavy snow',77:'Snow grains',80:'Showers',81:'Showers',82:'Heavy showers',85:'Snow showers',86:'Snow showers',95:'Thunderstorm',96:'Thunderstorm',99:'Thunderstorm'}

def r(x): return int(np.floor(x + 0.5))
def fmt_h(h): return f"{h % 12 or 12} {'AM' if h < 12 else 'PM'}"
def feel(t): return 'freezing' if t<3 else 'cold' if t<10 else 'chilly' if t<15 else 'mild' if t<20 else 'pleasant' if t<25 else 'warm' if t<30 else 'hot'

url = (f"https://api.open-meteo.com/v1/forecast?latitude={cfg['lat']}&longitude={cfg['lon']}"
       "&hourly=apparent_temperature,temperature_2m,precipitation_probability,weather_code"
       "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max&timezone=auto&forecast_days=6")
j = json.load(open(os.environ["WX_FILE"])) if os.environ.get("WX_FILE") else json.load(urllib.request.urlopen(url, timeout=30))
days = {}
for i, d in enumerate(j["daily"]["time"]):
    days[d] = dict(max=j["daily"]["temperature_2m_max"][i], min=j["daily"]["temperature_2m_min"][i], wind=j["daily"]["wind_speed_10m_max"][i] or 0, code=j["daily"]["weather_code"][i], hours={})
for i, t in enumerate(j["hourly"]["time"]):
    d, h = t[:10], int(t[11:13])
    if d in days:
        days[d]["hours"][h] = dict(feel=j["hourly"]["apparent_temperature"][i], temp=j["hourly"]["temperature_2m"][i], rain=j["hourly"]["precipitation_probability"][i] or 0, code=j["hourly"]["weather_code"][i])

def body(d, is_today, word='tomorrow'):
    hm, he = d["hours"].get(AM, {}), d["hours"].get(PM, {})
    rain = max([d["hours"].get(h, {}).get("rain", 0) or 0 for h in range(AM, PM + 1)] or [0])
    aM, aE = hm.get("temp", d["min"]), he.get("temp", d["max"]); fM, fE = hm.get("feel", aM), he.get("feel", aE)
    cnt = Counter(d["hours"][h]["code"] for h in range(AM, PM + 1) if h in d["hours"] and d["hours"][h]["code"] is not None)
    sev = [c for c, n in cnt.most_common() if c >= 51]
    code = sev[0] if sev and cnt[sev[0]] >= 2 else (cnt.most_common(1)[0][0] if cnt else d["code"])
    aM, aE, fM, fE = r(aM), r(aE), r(fM), r(fE)
    day = "today" if is_today else (word if word == "tomorrow" else "on " + word)
    s = [f"Here's the weather {day}. It's {(WMO.get(code) or 'mixed weather').lower()}, with a high of {r(d['max'])} and a low of {r(d['min'])} degrees.",
         f"At {fmt_h(AM)} it will be about {aM} degrees{f', but it will feel more like {fM}' if abs(fM-aM)>=2 else ''}, so a {feel(fM)} start.",
         f"By {fmt_h(PM)} it should be around {aE}{f', feeling like {fE}' if abs(fE-aE)>=2 else ''}, which is {feel(fE)}."]
    s.append(f"Rain is likely, with a {rain} percent chance." if rain >= 50 else f"There's a small chance of rain, around {rain} percent." if rain >= 25 else "It should stay dry.")
    if r(d["wind"]) >= 30: s.append(f"It will be windy, with wind up to {r(d['wind'])} kilometres an hour.")
    return s

tts = Kokoro(os.path.join(HERE, "model/kokoro-v1.0.int8.onnx"), os.path.join(HERE, "model/voices-v1.0.bin"))
def record(lines, path):
    parts = []
    for i, l in enumerate(lines):
        a, sr = tts.create(l, voice=VOICE, speed=1.0, lang="en-us")
        parts += [a, np.zeros(int(sr * 0.35), dtype=a.dtype)]
    wav = path + ".wav"; sf.write(wav, np.concatenate(parts), sr)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", wav, "-ac", "1", "-b:a", "64k", path], check=True); os.remove(wav)

os.makedirs(OUT, exist_ok=True)
from datetime import date, timedelta
all_d = j["daily"]["time"]; t0 = date.fromisoformat(all_d[0])
nxt = next(x for x in all_d[1:] if date.fromisoformat(x).weekday() < 5)
word = "tomorrow" if date.fromisoformat(nxt) == t0 + timedelta(days=1) else date.fromisoformat(nxt).strftime("%A")
dates = [all_d[0], nxt]
for i, d in enumerate(dates):
    lines = body(days[d], i == 0, word)
    record(lines, os.path.join(OUT, d + ".mp3"))
    meta = dict(date=d, name=NAME, leave_hour=AM, home_hour=PM, lat=cfg["lat"], lon=cfg["lon"], voice=VOICE, lines=lines,
                made=datetime.now(timezone.utc).isoformat(timespec="minutes"))
    json.dump(meta, open(os.path.join(OUT, d + ".json"), "w"), indent=1)
n = f", {NAME}" if NAME else ""
greet = {"morning": f"Good morning{n}.", "afternoon": f"Good afternoon{n}.", "evening": f"Good evening{n}.", "tomorrow": (f"{NAME}, here" if NAME else "Here") + f" is {word}."}
for k, t in greet.items(): record([t], os.path.join(OUT, f"greet-{k}.mp3"))
# the same greetings with no name, played when the name in the app is someone else's
plain = {"morning": "Good morning.", "afternoon": "Good afternoon.", "evening": "Good evening.", "tomorrow": f"Here is {word}."}
for k, t in plain.items(): record([t], os.path.join(OUT, f"greet-{k}-plain.mp3"))
json.dump(dict(dates=dates, name=NAME, voice=VOICE), open(os.path.join(OUT, "index.json"), "w"))
print("recorded", dates)
