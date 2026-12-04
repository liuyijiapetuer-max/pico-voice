/**
 * rasterize_review.cjs — 把评审 PDF 每一页光栅化成 PNG（真实 PDF 页面，不是 HTML 截图）
 * 用于交付前视觉校验：分页留白、元素重叠、CJK 字形是否正确
 */
const http = require('http');
const fs = require('fs');
const path = require('path');

const root = path.resolve(__dirname, '..', '..');           // 仓库根（vendor/ 在这里）
const base = path.resolve(__dirname);                        // 本文档目录
const pdfAbs = path.join(base, '声之建筑-模拟器实测修改意见.pdf');
const pdfRel = '/' + path.relative(root, pdfAbs).split(path.sep).map(encodeURIComponent).join('/');
const outDir = path.join(base, 'pages');
fs.mkdirSync(outDir, { recursive: true });
for (const f of fs.readdirSync(outDir)) {
  if (/^p\d+\.png$/.test(f)) fs.unlinkSync(path.join(outDir, f));
}

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.pdf': 'application/pdf'
};

const server = http.createServer((req, res) => {
  const p = decodeURIComponent(req.url.split('?')[0]);
  const file = path.join(root, p === '/' ? '/pdfview.html' : p);
  if (!file.startsWith(root) || !fs.existsSync(file) || fs.statSync(file).isDirectory()) {
    res.writeHead(404); res.end('nf'); return;
  }
  res.writeHead(200, { 'Content-Type': MIME[path.extname(file)] || 'application/octet-stream' });
  fs.createReadStream(file).pipe(res);
});

(async () => {
  await new Promise(r => server.listen(0, '127.0.0.1', r));
  const port = server.address().port;
  const origin = `http://127.0.0.1:${port}`;

  const { chromium } = require(require('child_process').execSync('npm root -g').toString().trim() + '/playwright');
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1000, height: 1400 } });
  const errs = [];
  page.on('console', m => { if (m.type() === 'error') errs.push(m.text()); });
  page.on('pageerror', e => errs.push(String(e)));

  // 页面内直接 fetch PDF，再交给 pdf.js 渲染
  await page.addInitScript((url) => { window.__pdfUrl = url; }, pdfRel);
  await page.goto(origin + '/reports/review-20261204/pdfview_review.html', { waitUntil: 'networkidle', timeout: 60000 });
  await page.waitForFunction(() => window.__ready === true, { timeout: 120000 });

  const count = await page.evaluate(() => window.__pageCount);
  for (let i = 1; i <= count; i++) {
    await page.evaluate(async (n) => {
      const cv = document.getElementById('cv');
      const ctx = cv.getContext('2d');
      ctx.clearRect(0, 0, cv.width, cv.height);
      const pg = await window.__pdf.getPage(n);
      const vp = pg.getViewport({ scale: 1.6 });
      cv.width = Math.ceil(vp.width);
      cv.height = Math.ceil(vp.height);
      await pg.render({ canvasContext: ctx, viewport: vp }).promise;
    }, i);
    const el = await page.$('#cv');
    await el.screenshot({ path: path.join(outDir, `p${String(i).padStart(2, '0')}.png`) });
  }

  console.log(JSON.stringify({ pages: count, out: outDir, errors: errs.slice(0, 5) }));
  await browser.close();
  server.close();
})();
