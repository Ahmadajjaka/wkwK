# نور ورحمة — Cloudflare Worker Proxy (`bajaj`)

هذا المجلد يحتوي على كود Cloudflare Worker المحمي لنقطة النهاية:
`https://bajaj.ghifaramamo.workers.dev/chat`
ونقطة فحص الجاهزية:
`https://bajaj.ghifaramamo.workers.dev/health`
والمتصل مباشرةً بواجهة Numes AI الرسمية:
`https://api.numes.ai/api/v1/chat/completions`

## طبقات الحماية المطبّقة على الخادم
- **حفظ المفتاح سرياً في Cloudflare Secrets**: يُقرأ `NUMES_API_KEY` من `env.NUMES_API_KEY` فقط ولا يُضمَّن أبداً داخل تطبيق أندرويد أو مستودع الشيفرة.
- **تحديد معدل الطلبات (Rate Limiting)**: تقييد عدد الطلبات لكل عنوان IP عبر `CF-Connecting-IP` (مع دعم ربط Cloudflare `RATE_LIMITER` الموزّع أو المحدّد الزمني المدمج) وإرجاع `429 Too Many Requests` مع ترويسة `Retry-After`.
- **التحقق من حجم الطلب وبنيته**: رفض أي طلب يتجاوز `16 KB` برمز `413`، والتحقق من أن `messages` مصفوفة غير فارغة بحد أقصى `20` رسالة و`2000` حرف للرسالة الواحدة.
- **منع إساءة الاستخدام وحقن النظام**: قبول أدوار `user` و`assistant` فقط، ومنع حقن دور `system` من العميل، وتثبيت نموذج `deepseek/deepseek-v4.1-flash` وموجه النظام على الخادم مع معالجة تلقائية لتجاوز طول التفكير.

## النشر التلقائي عبر GitHub Actions
يتم اختبار العامل ونشره تلقائياً مع مسار بناء APK عند إضافة الأسرار التالية في GitHub Repository Secrets:
- `CLOUDFLARE_API_TOKEN` (صلاحية Edit Cloudflare Workers)
- `CLOUDFLARE_ACCOUNT_ID`
- `NUMES_API_KEY` (يُرفع سرياً إلى العامل تلقائياً عبر Wrangler)
- `CLOUDFLARE_WORKER_URL` (اختياري، في حال استخدام نطاق مخصص بدل `https://bajaj.ghifaramamo.workers.dev/chat`)

## النشر والاختبار اليدوي
```bash
cd cloudflare-worker
node --test
npx wrangler secret put NUMES_API_KEY
npx wrangler deploy
```
