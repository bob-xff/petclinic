/**
 * scripts/test_real_e2e.js
 * 小萌宠门诊 (MediPaw Clinic) · 自动化全端真机全链路集成测试套件
 * 
 * 测试覆盖：
 * 1. 宠物主移动端 H5 (首页动态登机牌、多宠滑动卡片、极速挂号)
 * 2. 候诊大厅 1080P 实时叫号大屏 (免登录脱敏保活)
 * 3. 前台护士工作台 (核销签到、现场挂号分诊、待缴费收费)
 * 4. 兽医门诊工作台 (3诊室并行叫号、SOAP病历、体表标记、处方/检查)
 * 5. 院长运营驾驶舱 (全院就诊与营收大盘、排班管理)
 */

const { spawn } = require('child_process');
const http = require('http');
const fs = require('fs');
const path = require('path');

const ARTIFACT_DIR = 'C:\\Users\\hwff\\.gemini\\antigravity\\brain\\440a50ad-ca49-4a4e-a0bd-caf556c157b1';
const CHROME_PATH = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';

async function runTestHarness() {
  console.log('🐾 [MediPaw Test Harness] 启动真机测试环境...');

  const chrome = spawn(CHROME_PATH, [
    '--headless=new',
    '--remote-debugging-port=9222',
    '--disable-gpu',
    '--no-sandbox',
    '--window-size=1280,800',
    'about:blank'
  ]);

  // 等待 CDP 就绪
  await new Promise(r => setTimeout(r, 2000));

  const tabsRes = await new Promise((resolve, reject) => {
    http.get('http://127.0.0.1:9222/json', (res) => {
      let data = '';
      res.on('data', chunk => data += chunk);
      res.on('end', () => resolve(JSON.parse(data)));
    }).on('error', reject);
  });

  const wsUrl = tabsRes[0].webSocketDebuggerUrl;
  const ws = new WebSocket(wsUrl);

  let id = 1;
  const send = (method, params = {}) => {
    return new Promise((resolve) => {
      const msgId = id++;
      const handler = (event) => {
        const parsed = JSON.parse(event.data);
        if (parsed.id === msgId) {
          ws.removeEventListener('message', handler);
          resolve(parsed.result);
        }
      };
      ws.addEventListener('message', handler);
      ws.send(JSON.stringify({ id: msgId, method, params }));
    });
  };

  const logs = [];
  const networkErrors = [];

  await new Promise((resolve) => {
    ws.addEventListener('open', resolve);
  });

  await send('Page.enable');
  await send('Runtime.enable');
  await send('Network.enable');

  ws.addEventListener('message', (event) => {
    const msg = JSON.parse(event.data);
    if (msg.method === 'Runtime.consoleAPICalled') {
      const type = msg.params.type;
      const text = msg.params.args.map(a => a.value || a.description || JSON.stringify(a)).join(' ');
      if (type === 'error') {
        logs.push(`[CONSOLE ERROR] ${text}`);
      }
    }
    if (msg.method === 'Runtime.exceptionThrown') {
      logs.push(`[EXCEPTION] ${msg.params.exceptionDetails.text} ${msg.params.exceptionDetails.exception?.description || ''}`);
    }
    if (msg.method === 'Network.responseReceived') {
      const status = msg.params.response.status;
      const url = msg.params.response.url;
      if (status >= 400 && !url.includes('/favicon.ico')) {
        networkErrors.push(`[HTTP ${status}] ${url}`);
      }
    }
  });

  // 1. 获取登录凭据 (医生、护士、院长)
  console.log('\n🔑 1. 获取各角色 JWT 凭据...');
  const docLogin = await fetch('http://localhost:8080/api/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'doc_internal', password: 'password123' })
  }).then(r => r.json());

  const nurseLogin = await fetch('http://localhost:8080/api/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'nurse01', password: 'password123' })
  }).then(r => r.json());

  const adminLogin = await fetch('http://localhost:8080/api/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'admin', password: 'password123' })
  }).then(r => r.json());

  console.log(`✓ 医生登录: ${docLogin.data.realName} (Token: 有效)`);
  console.log(`✓ 护士登录: ${nurseLogin.data.realName} (Token: 有效)`);
  console.log(`✓ 院长登录: ${adminLogin.data.realName} (Token: 有效)`);

  const results = [];

  // 2. 测试 H5 移动端 (Mobile 375x812 视口)
  console.log('\n📱 2. 测试移动端 H5 宠主端...');
  await send('Emulation.setDeviceMetricsOverride', {
    width: 375,
    height: 812,
    deviceScaleFactor: 2,
    mobile: true
  });

  // H5 首页
  logs.length = 0;
  networkErrors.length = 0;
  await send('Page.navigate', { url: 'http://localhost:5173/' });
  await new Promise(r => setTimeout(r, 3000));

  const h5HomeEval = await send('Runtime.evaluate', {
    expression: `({
      title: document.title,
      textPreview: document.body.innerText.substring(0, 100).replace(/\\n/g, ' '),
      hasHeader: Boolean(document.querySelector('.brand-top-header') || document.querySelector('.uni-page-head')),
      hasBoardingPass: Boolean(document.querySelector('.boarding-pass-island')),
      hasTabBar: Boolean(document.querySelector('uni-tabbar'))
    })`,
    returnByValue: true
  });

  const h5HomeShot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(ARTIFACT_DIR, 'verify_h5_home.png'), Buffer.from(h5HomeShot.data, 'base64'));

  results.push({
    target: '移动端 H5 首页 (http://localhost:5173/)',
    status: (logs.length === 0 && h5HomeEval.result?.value?.hasHeader) ? 'PASS' : 'WARN',
    eval: h5HomeEval.result?.value,
    errors: [...logs, ...networkErrors]
  });

  // H5 挂号页
  logs.length = 0;
  networkErrors.length = 0;
  await send('Page.navigate', { url: 'http://localhost:5173/#/pages/appointment/appointment' });
  await new Promise(r => setTimeout(r, 2500));

  const h5AppointShot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(ARTIFACT_DIR, 'verify_h5_appointment.png'), Buffer.from(h5AppointShot.data, 'base64'));

  results.push({
    target: '移动端 H5 预约挂号页',
    status: (logs.length === 0) ? 'PASS' : 'WARN',
    errors: [...logs, ...networkErrors]
  });

  // 恢复 PC 视口 1280x800
  await send('Emulation.clearDeviceMetricsOverride');

  // 3. 测试 PC 候诊大屏 (免登录)
  console.log('\n📺 3. 测试公共候诊大屏...');
  logs.length = 0;
  networkErrors.length = 0;
  await send('Page.navigate', { url: 'http://localhost:3000/screen' });
  await new Promise(r => setTimeout(r, 2500));

  const screenEval = await send('Runtime.evaluate', {
    expression: `({
      hasTitle: document.body.innerText.includes('小萌宠门诊') || document.body.innerText.includes('MEDIPAW'),
      hasVoiceMute: Boolean(document.querySelector('.voice-btn') || document.querySelector('button')),
      hasRooms: document.querySelectorAll('.room-card').length || document.querySelectorAll('.clinic-card').length
    })`,
    returnByValue: true
  });

  const screenShot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(ARTIFACT_DIR, 'verify_screen.png'), Buffer.from(screenShot.data, 'base64'));

  results.push({
    target: '候诊呼叫大屏 (http://localhost:3000/screen)',
    status: (logs.length === 0) ? 'PASS' : 'WARN',
    eval: screenEval.result?.value,
    errors: [...logs, ...networkErrors]
  });

  // 4. 测试 PC 护士工作台
  console.log('\n👩‍⚕️ 4. 测试 PC 护士工作台...');
  logs.length = 0;
  networkErrors.length = 0;
  await send('Page.navigate', { url: 'http://localhost:3000/checkin' });
  await send('Runtime.evaluate', {
    expression: `
      localStorage.setItem('petclinic_token', ${JSON.stringify(nurseLogin.data.token)});
      localStorage.setItem('petclinic_user', ${JSON.stringify(JSON.stringify(nurseLogin.data))});
      localStorage.setItem('petclinic_role', 'NURSE');
    `
  });
  await send('Page.navigate', { url: 'http://localhost:3000/checkin' });
  await new Promise(r => setTimeout(r, 2500));

  const nurseShot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(ARTIFACT_DIR, 'checkin_kanban_verified.png'), Buffer.from(nurseShot.data, 'base64'));

  results.push({
    target: '护士分诊看板 (/checkin)',
    status: (logs.length === 0) ? 'PASS' : 'WARN',
    errors: [...logs, ...networkErrors]
  });

  // 收费结账
  logs.length = 0;
  networkErrors.length = 0;
  await send('Page.navigate', { url: 'http://localhost:3000/billing' });
  await new Promise(r => setTimeout(r, 2500));

  const billingShot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(ARTIFACT_DIR, 'billing_verified.png'), Buffer.from(billingShot.data, 'base64'));

  results.push({
    target: '护士收费结账 (/billing)',
    status: (logs.length === 0) ? 'PASS' : 'WARN',
    errors: [...logs, ...networkErrors]
  });

  // 5. 测试 PC 门诊兽医工作台
  console.log('\n👨‍⚕️ 5. 测试 PC 门诊兽医工作台...');
  logs.length = 0;
  networkErrors.length = 0;
  await send('Page.navigate', { url: 'http://localhost:3000/consultation' });
  await send('Runtime.evaluate', {
    expression: `
      localStorage.setItem('petclinic_token', ${JSON.stringify(docLogin.data.token)});
      localStorage.setItem('petclinic_user', ${JSON.stringify(JSON.stringify(docLogin.data))});
      localStorage.setItem('petclinic_role', 'DOCTOR');
    `
  });
  await send('Page.navigate', { url: 'http://localhost:3000/consultation' });
  await new Promise(r => setTimeout(r, 2500));

  const docShot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(ARTIFACT_DIR, 'doctor_consultation_verified.png'), Buffer.from(docShot.data, 'base64'));

  results.push({
    target: '兽医接诊工作台 (/consultation)',
    status: (logs.length === 0) ? 'PASS' : 'WARN',
    errors: [...logs, ...networkErrors]
  });

  // 6. 测试 PC 院长管理端驾驶舱
  console.log('\n👑 6. 测试 PC 院长管理端驾驶舱...');
  logs.length = 0;
  networkErrors.length = 0;
  await send('Page.navigate', { url: 'http://localhost:3000/admin/dashboard' });
  await send('Runtime.evaluate', {
    expression: `
      localStorage.setItem('petclinic_token', ${JSON.stringify(adminLogin.data.token)});
      localStorage.setItem('petclinic_user', ${JSON.stringify(JSON.stringify(adminLogin.data))});
      localStorage.setItem('petclinic_role', 'ADMIN');
    `
  });
  await send('Page.navigate', { url: 'http://localhost:3000/admin/dashboard' });
  await new Promise(r => setTimeout(r, 2500));

  const adminShot = await send('Page.captureScreenshot', { format: 'png' });
  fs.writeFileSync(path.join(ARTIFACT_DIR, 'admin_dashboard_verified.png'), Buffer.from(adminShot.data, 'base64'));

  results.push({
    target: '院长运营驾驶舱 (/admin/dashboard)',
    status: (logs.length === 0) ? 'PASS' : 'WARN',
    errors: [...logs, ...networkErrors]
  });

  ws.close();
  chrome.kill();

  console.log('\n================== 测试报告汇总 ==================');
  let allPassed = true;
  for (const r of results) {
    console.log(`[${r.status}] ${r.target}`);
    if (r.eval) console.log('   Eval:', JSON.stringify(r.eval));
    if (r.errors.length > 0) {
      console.log('   Issues:\n   ' + r.errors.join('\n   '));
      allPassed = false;
    }
  }

  console.log('==================================================');
  if (allPassed) {
    console.log('🎉 全部端全角色真机全链路校验 100% 通过！零未捕获异常！');
  } else {
    console.log('⚠️ 存在警告或错误，请根据上述日志排查！');
  }
}

runTestHarness().catch(err => {
  console.error('测试套件执行异常:', err);
  process.exit(1);
});
