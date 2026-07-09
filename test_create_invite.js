const http = require('http');

// Hardcoded trainer token obtained from test_register_trainer output
const token = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpZCI6IjZhNGU1MWI4N2MzYWU0M2U0YjZlMDRlYyIsImlhdCI6MTc4MzUxNzYyNCwiZXhwIjoxNzg2MTA5NjI0fQ.Hb_D3IdsKNBsFdKV0td5RomS5r1LgpRHQbOv7tCtcGI';

const data = JSON.stringify({
  name: 'Invited Trainee',
  email: '',
  dob: '1995-01-01',
  gender: 'Male',
  height: 170,
  weight: 70,
  goal: 'Fat Loss',
  expiryDays: 30
});

const options = {
  hostname: 'localhost',
  port: 5000,
  path: '/api/trainer/trainees',
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Content-Length': Buffer.byteLength(data),
    'Authorization': 'Bearer ' + token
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
