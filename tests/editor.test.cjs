const {test}=require('node:test');
const assert=require('node:assert/strict');
const {encode}=require('../app/src/main/assets/editor.js');
test('URL encoding and decoding',()=>{assert.equal(encode('hello world?','url'),'hello%20world%3F');assert.equal(encode('hello%20world','unurl'),'hello world');});
test('JSON and unicode',()=>{assert.deepEqual(JSON.parse(encode('{"a":1}','json')),{a:1});assert.equal(encode('é','hex'),'c3 a9');});
test('invalid input and caps',()=>{assert.throws(()=>encode('%XX','unurl'));assert.throws(()=>encode('{','json'));assert.throws(()=>encode('x','unknown'));assert.throws(()=>encode('x'.repeat(65537),'hex'));});
