// Run with node tools/coppercode.test.cjs. The scanner itself has no Node dependency.
const fs = require('node:fs');
const assert = require('node:assert/strict');
const html = fs.readFileSync(__dirname + '/coppercode.html', 'utf8');
const source = html.split('<script>')[1].split('const $=id')[0];
const {correct,pack,syndrome,scan,locations,palette,decodeText} =
    new Function(source + ';return {correct,pack,syndrome,scan,locations,palette,decodeText}')();

const encoded = Array.from('206414417113664071322675737362147113422671712614737362010244155734070145344415573106244014427061'.padEnd(216,'0'),Number);
assert.equal(decodeText(encoded),'你好，世界！\nCopperCode 2.1');
assert.equal(decodeText(Array(216).fill(0)),null);
encoded[215]=1;
assert.equal(decodeText(encoded),null);

const data = Array.from({length:216}, (_,i)=>i%8);
const digits = data.concat(Array.from('111567222654',Number));
const words = pack(digits);
assert.deepEqual(syndrome(words), [0,0,0,0]);
for (let i=0;i<76;i++) {
    for (let j=i+1;j<76;j++) {
        for (const value of [511, 123]) {
            const damaged=words.slice();
            damaged[i]^=511; damaged[j]^=value;
            assert.deepEqual(correct(damaged), words);
        }
    }
}
for (const erasures of [[0,7,26,75],[2,73,74,75],[0,1],[50]]) {
    const damaged=words.slice();
    for (const i of erasures) damaged[i]^=345;
    if (erasures.length<=2) damaged[17]^=275;
    assert.deepEqual(correct(damaged,erasures),words);
}
assert.equal(locations.length,228);
const cells=Array(256).fill(8);
cells[17]=cells[30]=cells[225]=9;cells[255]=10;
locations.forEach(([x,y],i)=>cells[Math.floor(y)*16+Math.floor(x)]=digits[i]);
// Two damaged modules, including a parity module. Simulate an off-white display and sensor noise.
cells[4]^=3; cells[249]^=1;
const width=320, pixels=new Uint8ClampedArray(width*width*4);
for(let y=0;y<width;y++)for(let x=0;x<width;x++){
    const c=palette[cells[Math.floor(y/20)*16+Math.floor(x/20)]];
    const noise=5*Math.sin(x*13+y*7);
    pixels.set([c[0]+noise,c[1]*.91+noise,c[2]*.82+noise,255],4*(y*width+x));
}
const reading=scan({width,height:width,data:pixels});
assert.deepEqual(reading.data,data);
assert.equal(reading.changed,2);
console.log('CopperCode: all 2850 pairs, erasures, and optical round trip passed');
