#!/bin/bash
node -e "
const dns = require('dns');
dns.lookup('localhost', function(err, addr, family) {
  console.log('localhost resolves to:', addr, 'family:', family);
});
"

