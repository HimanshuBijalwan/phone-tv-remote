# Resolves media3 and what it needs from Google's and Maven Central's repositories, checking each published SHA-1.
import urllib.request as u,xml.etree.ElementTree as E,re,os,hashlib,zipfile,io
R=['https://dl.google.com/dl/android/maven2/','https://repo1.maven.org/maven2/'];N={'m':'http://maven.apache.org/POM/4.0.0'}
def get(p):
    for r in R:
        try:
            b=u.urlopen(r+p,timeout=25).read();h=u.urlopen(r+p+'.sha1',timeout=25).read().decode().split()[0];assert hashlib.sha1(b).hexdigest()==h,p;return b
        except u.HTTPError:continue
    raise SystemExit('missing '+p)
import urllib.error;u.HTTPError=urllib.error.HTTPError
V=lambda v:[int(x) if x.isdigit() else 0 for x in re.split(r'[.-]',v)]
got={};q=[('androidx.media3',a,'1.2.1') for a in('media3-exoplayer','media3-exoplayer-dash','media3-exoplayer-hls')]
while q:
    g,a,v=q.pop(0)
    if a in got and V(got[a][1])>=V(v):continue
    d=f"{g.replace('.','/')}/{a}/{v}/{a}-{v}";x=E.fromstring(get(d+'.pom'));k=x.findtext('m:packaging','jar',N);got[a]=(g,v,d,k)
    for e in x.findall('m:dependencies/m:dependency',N):
        if e.findtext('m:scope','compile',N) in('compile','runtime') and e.findtext('m:optional','',N)!='true':
            w=(e.findtext('m:version','',N) or '').strip('[]');
            if w and '$' not in w:q.append((e.findtext('m:groupId','',N),e.findtext('m:artifactId','',N),w))
O='out/player-lib';os.makedirs(O,exist_ok=True);rules=''
for a,(g,v,d,k) in sorted(got.items()):
    b=get(d+('.aar' if k=='aar' else '.jar'))
    if k=='aar':
        z=zipfile.ZipFile(io.BytesIO(b));b=z.read('classes.jar')
        if 'proguard.txt' in z.namelist():rules+=z.read('proguard.txt').decode()+'\n'
    open(f'{O}/{a}.jar','wb').write(b);print(a,v,k,len(b))
open(f'{O}/rules.pro','w').write(rules)
