const http = require('http');

const data = JSON.stringify({ code: 'ANUP-7880-C801' });

const options = {
  hostname: 'localhost',
  port: 5000,
  path: '/api/auth/trainee/login',
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Content-Length': Buffer.byteLength(data)
  }
};

const req = http.request(options, (res) => {
  let body = '';
  res.on('data', (chunk) => body += chunk);
  res.on('end', () => {
    console.log('STATUS', res.statusCode);
    try { console.log('BODY', JSON.parse(body)); }
    catch (e) { console.log('RAW', body); }
  });
});

req.on('error', (e) => console.error(e));
req.write(data);
req.end();
