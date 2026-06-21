// 自动检测当前局域网 IP，写入 config.js
// 每次切换网络后，重新运行此脚本即可
// 使用方式: node scripts/update-ip.js [端口号，默认8080]

const os = require('os');
const fs = require('fs');
const path = require('path');

const port = process.argv[2] || '8080';

function getLocalIP() {
  const interfaces = os.networkInterfaces();
  for (const name of Object.keys(interfaces)) {
    for (const iface of interfaces[name]) {
      // 跳过内部地址和非 IPv4
      if (iface.family !== 'IPv4' || iface.internal) continue;
      // 优先选择 192.168.x.x 或 10.x.x.x 局域网地址
      if (iface.address.startsWith('192.168.') ||
          iface.address.startsWith('10.') ||
          iface.address.startsWith('172.')) {
        return iface.address;
      }
    }
  }
  return '127.0.0.1';
}

const ip = getLocalIP();
const configPath = path.join(__dirname, '..', 'config.js');

const content = `// 本地开发配置文件，不会被提交到 git
// 此文件由 scripts/update-ip.js 自动生成，每次切换网络后请重新运行
module.exports = {
  baseUrl: 'http://${ip}:${port}/api',
  wsUrl: 'ws://${ip}:${port}/ws'
}
`;

fs.writeFileSync(configPath, content);
console.log(`config.js 已更新: baseUrl = http://${ip}:${port}/api`);
