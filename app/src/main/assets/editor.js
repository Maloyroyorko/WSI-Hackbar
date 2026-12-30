(function (root) {
  'use strict';
  function encode(value, mode) {
    if (typeof value !== 'string' || value.length > 65536) throw new Error('Input exceeds the editor limit.');
    if (mode === 'url') return encodeURIComponent(value);
    if (mode === 'unurl') return decodeURIComponent(value);
    if (mode === 'json') return JSON.stringify(JSON.parse(value), null, 2);
    if (mode === 'hex') return Array.from(new TextEncoder().encode(value), n => n.toString(16).padStart(2, '0')).join(' ');
    if (mode === 'base64') {
      const bytes = new TextEncoder().encode(value);
      return btoa(Array.from(bytes, n => String.fromCharCode(n)).join(''));
    }
    if (mode === 'unbase64') return new TextDecoder('utf-8', {fatal:true}).decode(Uint8Array.from(atob(value), c => c.charCodeAt(0)));
    if (mode === 'binary') return Array.from(new TextEncoder().encode(value), n => n.toString(2).padStart(8, '0')).join(' ');
    if (mode === 'ascii') return Array.from(new TextEncoder().encode(value), n => String(n)).join(' ');
    if (mode === 'html') return value.replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
    if (mode === 'unicode') return Array.from(value, c => 'U+' + c.codePointAt(0).toString(16).toUpperCase().padStart(4,'0')).join(' ');
    throw new Error('Unknown operation.');
  }
  if (typeof module !== 'undefined') module.exports = {encode};
  else root.WSIEditor = Object.freeze({encode});
})(typeof globalThis === 'undefined' ? this : globalThis);
