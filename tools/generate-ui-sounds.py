"""Original, short PCM cues. No downloaded audio or runtime synthesizer."""
from pathlib import Path
import math,struct,wave
out=Path('legacy/android/app/src/main/res/raw');out.mkdir(exist_ok=True)
for name,notes,duration in [('ui_click',[1000],.035),('ui_advance',[620,830],.09),('ui_correct',[523,659,784],.18),('ui_review',[440,349],.13),('ui_complete',[523,659,784,1046],.26)]:
    rate=22050;data=[]
    for i in range(int(rate*duration)):
        t=i/rate;step=min(int(t/duration*len(notes)),len(notes)-1)
        local=(t/(duration/len(notes)))%1
        envelope=min(local*12,1)*(1-local)**1.5
        value=math.sin(2*math.pi*notes[step]*t)*envelope*.35
        data.append(struct.pack('<h',int(value*32767)))
    with wave.open(str(out/(name+'.wav')),'wb') as f:
        f.setnchannels(1);f.setsampwidth(2);f.setframerate(rate);f.writeframes(b''.join(data))
