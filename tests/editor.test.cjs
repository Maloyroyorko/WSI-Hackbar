const {test}=require('node:test');
const assert=require('node:assert/strict');
const {encode}=require('../app/src/main/assets/editor.js');
test('URL encoding and decoding',()=>{assert.equal(encode('hello world?','url'),'hello%20world%3F');assert.equal(encode('hello%20world','unurl'),'hello world');});
test('JSON and unicode',()=>{assert.deepEqual(JSON.parse(encode('{"a":1}','json')),{a:1});assert.equal(encode('é','hex'),'c3 a9');});
test('invalid input and caps',()=>{assert.throws(()=>encode('%XX','unurl'));assert.throws(()=>encode('{','json'));assert.throws(()=>encode('x','unknown'));assert.throws(()=>encode('x'.repeat(65537),'hex'));});

test('offline encoding utilities',()=>{assert.equal(encode('é','base64'),'w6k=');assert.equal(encode('w6k=','unbase64'),'é');assert.equal(encode('A','binary'),'01000001');assert.equal(encode('A','ascii'),'65');assert.equal(encode('<&','html'),'&lt;&amp;');assert.equal(encode('😀','unicode'),'U+1F600');});
