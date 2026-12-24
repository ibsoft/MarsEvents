import re,json,datetime,urllib.request,urllib.parse,csv,math,pathlib
root=pathlib.Path('/home/ioannisb/Development/AstroChronos')
w=pathlib.Path('work/moon-peaks');w.mkdir(exist_ok=True)
s=(root/'core/build/test-results/test/TEST-org.marsevents.core.MoonTest.xml').read_text()
peaks=re.findall(r'Elongation (PHOBOS|DEIMOS) (\S+) ([\d.]+)',s)
rows=[]
for moon,t,sep in peaks:
 if any(r['moon']==moon for r in rows):continue
 dt=datetime.datetime.fromisoformat(t.replace('Z','+00:00')); dates=[dt+datetime.timedelta(seconds=v) for v in range(-180,181,30)]
 jd=[2440587.5+(d.timestamp()+69.184)/86400 for d in dates]
 vectors=[]
 for obj in [401 if moon=='PHOBOS' else 402,499]:
  p={'format':'text','COMMAND':f"'{obj}'",'CENTER':"'500@399'",'OBJ_DATA':"'NO'",'MAKE_EPHEM':"'YES'",'EPHEM_TYPE':"'VECTORS'",'TLIST':"'"+' '.join(map(str,jd))+"'",'REF_PLANE':"'FRAME'",'REF_SYSTEM':"'ICRF'",'VEC_TABLE':"'2'",'VEC_CORR':"'LT+S'",'OUT_UNITS':"'KM-S'",'CSV_FORMAT':"'YES'",'TIME_TYPE':"'TDB'"}
  url='https://ssd.jpl.nasa.gov/api/horizons.api?'+urllib.parse.urlencode(p)
  text=urllib.request.urlopen(url,timeout=60).read().decode();assert '$$SOE' in text,text[:300]
  (w/f'{moon}-{obj}.txt').write_text(text);(w/f'{moon}-{obj}-request.json').write_text(json.dumps({'url':url,'utc':[d.isoformat() for d in dates],'tdb_approximated_by_tt':True},indent=2))
  vectors.append([[float(x) for x in r[2:5]] for r in csv.reader(text.split('$$SOE')[1].split('$$EOE')[0].strip().splitlines())])
 def angle(a,b):
  c=[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]]
  return math.atan2(math.sqrt(sum(x*x for x in c)),sum(x*y for x,y in zip(a,b)))*206264.80624709636
 ys=[angle(a,b) for a,b in zip(*vectors)];i=max(range(len(ys)),key=ys.__getitem__);assert 0<i<len(ys)-1
 offset=30*.5*(ys[i-1]-ys[i+1])/(ys[i-1]-2*ys[i]+ys[i+1]);peak=dates[i]+datetime.timedelta(seconds=offset)
 record={'moon':moon,'app_utc':t,'jpl_peak_utc':peak.isoformat(),'difference_seconds':(peak-dt).total_seconds(),'jpl_separations_arcsec':ys,'utc':[d.isoformat() for d in dates]};rows.append(record);print(json.dumps(record),flush=True)
(w/'results.json').write_text(json.dumps(rows,indent=2))
