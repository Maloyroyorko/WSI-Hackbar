(function (root) {
  'use strict';
  function encode(value, mode) {
    if (typeof value !== 'string' || value.length > 65536) throw new Error('Input exceeds the editor limit.');
    if (mode === 'url') return encodeURIComponent(value);
    if (mode === 'unurl') return decodeURIComponent(value);
    if (mode === 'json') return JSON.stringify(JSON.parse(value), null, 2);
    if (mode === 'hex') return Array.from(new TextEncoder().encode(value), n => n.toString(16).padStart(2, '0')).join(' ');
    throw new Error('Unknown operation.');
  }
  if (typeof module !== 'undefined') module.exports = {encode};
  else root.WSIEditor = Object.freeze({encode});
})(typeof globalThis === 'undefined' ? this : globalThis);
