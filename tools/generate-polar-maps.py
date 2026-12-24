# Cartographic resampling of authoritative MOLA raster data; no synthetic terrain.
from PIL import Image
from pathlib import Path
import numpy as np,json,hashlib,sys
if len(sys.argv)!=3: raise SystemExit('Usage: generate-polar-maps.py INPUT_TILE_DIRECTORY OUTPUT_DIRECTORY')
root=Path(sys.argv[1]);out=Path(sys.argv[2]);out.mkdir(parents=True,exist_ok=True)
size=1200; radius=size*.43; yy,xx=np.mgrid[:size,:size];x=(xx+.5-size/2)/radius;y=(yy+.5-size/2)/radius;r=np.hypot(x,y)
abs_lat=90-np.degrees(2*np.arctan(r*np.tan(np.radians(15))))
manifest=[]
for north in [True,False]:
 hemi='60' if north else '-90';strip=np.zeros((960,11520,3),dtype=np.uint8)
 for i,lon in enumerate(range(0,360,30)):
  f=root/f'mola_N{hemi}_{lon:03}.png'
  with Image.open(f) as im:
   assert im.size==(7680,7680), (f,im.size)
   strip[:,i*960:(i+1)*960]=np.asarray(im.convert('RGB').resize((960,960),Image.Resampling.BOX))
  manifest.append(dict(file=f.name,url=f'https://mars.asu.edu/data/mola_color/large/mola_color_N{hemi}_{lon:03}.png',sha256=hashlib.sha256(f.read_bytes()).hexdigest()))
 lon=np.degrees(np.arctan2(x,y if north else -y))%360
 lat=abs_lat if north else -abs_lat
 sx=np.floor(lon*32).astype(int)%11520
 sy=np.floor(((90-lat) if north else (-60-lat))*32).astype(int).clip(0,959)
 rgb=np.zeros((size,size,3),dtype=np.uint8);rgb[:]=[10,12,17]
 valid=(r<=1)&(abs_lat<=88)
 rgb[valid]=strip[sy[valid],sx[valid]]
 rgb[(r<=1)&(abs_lat>88)]=[57,61,68]
 Image.fromarray(rgb).save(out/('north-map.png' if north else 'south-map.png'))
 print('projected',north,flush=True)
(out/'map-provenance.json').write_text(json.dumps(dict(source='NASA Mars Global Surveyor MOLA colour shaded relief, distributed by ASU',source_page='https://mars.asu.edu/data/mola_color/',license='US government scientific data; attribution retained. USGS source metadata describes public-domain use.',projection='Spherical polar stereographic, 60 degree boundary, east-positive longitudes; north 0E down, south 0E up; 90E right for both.',processing='Original 7680px tiles averaged to 960px per 30 degrees (32 pixels per degree); nearest-neighbour sampling into 1200px polar views. No invented data above 88 degrees.',map_role='Historical terrain elevation context, not a current ice boundary or navigational map.',tiles=manifest),indent=2))
