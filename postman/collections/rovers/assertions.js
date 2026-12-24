pm.test('HTTP 200',()=>pm.response.to.have.status(200));
const j=pm.response.json();
pm.test('Bounded point collection',()=>{pm.expect(j.type).to.eql('FeatureCollection');pm.expect(j.features.length).to.be.within(1,20);});
pm.test('Finite Mars coordinates and mission sol',()=>j.features.forEach(f=>{pm.expect(f.geometry.type).to.eql('Point');pm.expect(f.geometry.coordinates[0]).to.be.within(-180,360);pm.expect(f.geometry.coordinates[1]).to.be.within(-90,90);pm.expect(Number.isInteger(f.properties.sol ?? f.properties.Sol)).to.be.true;}));
