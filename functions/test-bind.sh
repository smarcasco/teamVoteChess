#!/bin/bash
node -e "
const net = require('net');
const s = net.createServer();
s.listen(9876, function() {
  const a = s.address();
  console.log('bound:', JSON.stringify(a));
  s.close();
});
"

