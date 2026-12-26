#!/usr/bin/env python3
"""Writes docs/religious-review.md: every religious text of the game, taken from its data, for a specialist to check.
Run it again after changing questions: python3 tools/content/make-review.py   (marks made in the old file are lost)"""
import json, os, re
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..')
L = os.path.join(ROOT, 'logic/src/main/kotlin/com/pugroups/charara/logic')
OUT = os.path.join(ROOT, 'docs', 'religious-review.md')
load = lambda n: json.load(open(os.path.join(ROOT, 'assets/data', n + '.json'), encoding='utf-8'))
read = lambda n: open(os.path.join(L, n), encoding='utf-8').read()
strip = lambda s: re.sub('[\u064b-\u0652\u0670\u0640]', '', s)

# whole contests that are about religion
TOPICS = set('''نسب النبي صلى الله عليه وسلم|السيرة النبوية|الأئمة والعلماء|الصيام|الزكاة والإنفاق|العقيدة|آداب وأذكار|أبو حنيفة|أحمد بن حنبل|
الخلافة الراشدة|القرآن الكريم|أركان الإسلام|قصص القرآن|سد مأرب|الأمم السابقة|السيرة|أهل اليمن|الصحابة|العقيدة الإسلامية|الأنبياء|مالك بن أنس|القاضي عياض|
آداب وأخلاق|سحنون|الشهور والأيام|الفاتحة والمعوذتان|مكة المكرمة|رحلة الحجاج|الإحرام والسعي|المدينة المنورة|آل بيت النبي|السابقون والعلماء|المسجد الأقصى|
الإسراء والمعراج|قصص الأنبياء|العقيدة والعبادات|من القرآن الكريم'''.replace('\n', '').split('|'))
# faith, worship, the Quran, hadith, prophets, companions, the imams
FAITH = re.compile(r'صلى الله|عليه السلام|عليها السلام|عليهما السلام|رضي الله|قال تعالى|قال الله|ذكر الله|ذكرها الله|ذكره الله|أقسم الله|بأمر الله|الأحد|نبي[ّ]? ?كريم|نبي ملك|القرآن|سورة|الحديث الصحيح|'
    r'أركان الإسلام|أركان الإيمان|الصلاة|صلاة|المصل|يؤذن|مؤذن|الأذان|الصائم|رمضان|الصيام|زكاة|الحجاج|الحج\b|الكعبة|زمزم|السعي|الطواف|التراويح|الفقهي|فقهي|الفقه|المذهب|مذهب|الإمام|إمام|القبلة|'
    r'الراشد|الصحاب|تابعي|البركة|بيوت الله|الأنبياء|الوحي|المؤمنين|ذي الحجة|الهجرية، |الجنابة|آداب الإسلام|المبشر|النووية|كتب التفسير|سبأ حين|أهل سبأ|مقام أعلى|الشهادتان')
# places and history of Islam: less urgent
PAST = re.compile(r'مسجد|جامع(?!ة| الفنا)|الجوامع|المسلم|الإسلام|هجرية|الهجرة\b|خليفة(?! ?في دبي)|الخلافة|المرابطين|الموحد|الأيوبي|عين جالوت|حطين|قاضي|القرويين|الزيتونة|الأزهر|مئذنة|المصحف|تعليم القرآن|المنبر|المحراب|مفسر|التفسير')
NOT = re.compile(r'برج خليفة|متحف الفن الإسلامي|موسم الهجرة|الشجرة التي تعد رمزا|الجامع بين العلم')
QUOTE = re.compile(r'قال تعالى|قوله تعالى|قال الله|يقال بين|أكمل|«[^»]{12,}»|قال النبي|كما في الحديث|في الحديث|الحديث الصحيح|الحديث:|رواه|متفق عليه|قوله')

def kind(topic, *texts):
    s = strip(' '.join(texts))
    if topic in TOPICS: return 'A'
    if NOT.search(s): return None
    return 'A' if FAITH.search(s) else 'B' if PAST.search(s) else None

lv = load('levels'); where = {}; count = {}
for l in lv['levels']:
    count[l['ch']] = count.get(l['ch'], 0) + 1
    where.setdefault((l['type'], l.get('ref', 0)), []).append('%s، المرحلة %d' % (lv['countries'][l['ch']]['name'], count[l['ch']]))
place = lambda t, r: '؛ '.join(where.get((t, r), ['غير مستعمل في المراحل حاليًا']))

out = []; total = {}
def add(code, q, right, wrong, note, quotes=True):
    total[code[0]] = total.get(code[0], 0) + 1
    mark = ' 📖' if quotes and QUOTE.search(strip(q + ' ' + note)) else ''
    out.append('- [ ] **%s**%s %s' % (code, mark, q))
    out.append('  - ✅ %s' % right + (' — ❌ ' + '، '.join(wrong) if wrong else ''))
    if note: out.append('  - الشرح: %s' % note)
def head(t): out.extend(['', '### ' + t, ''])

def contests(want):
    for i, l in enumerate(load('trivia')):
        qs = [(k, q) for k, q in enumerate(l['qs']) if kind(l['topic'], q['q'], q['o'][0], q['n']) == want]
        if not qs: continue
        head('%s (%s)' % (l['topic'], place('trivia', i)))
        for k, q in qs: add('م%d-%d' % (i + 1, k + 1), q['q'], q['o'][0], q['o'][1:], q['n'], want == 'A')
def riddles(want):
    for i, l in enumerate(load('quiz')):
        rs = [(k, r) for k, r in enumerate(l['riddles']) if kind('', r['q'], r['note']) == want]
        if not rs: continue
        head('%s (%s)' % (l['name'], place('riddle', i)))
        for k, r in rs: add('ل%d-%d' % (i + 1, k + 1), r['q'], r['a'], [], r['note'], want == 'A')
def friends(want):
    n = {c['id']: c['name'] for c in load('party')['cats']}
    for c in n:
        qs = [(k, q) for k, q in enumerate(load('party')['q']) if q['c'] == c and ('A' if c == 'din' else kind('', q['q'], q['o'][0], q['n']) or ('B' if c == 'sira' else None)) == want]
        if not qs: continue
        head(n[c])
        for k, q in qs: add('ص%d' % (k + 1), q['q'], q['o'][0], q['o'][1:], q['n'], want == 'A')

STR = r'"((?:[^"\\]|\\.)*)"'
def seasons():
    s = read('Season.kt'); s = s[s.index('object SeasonContent'):]
    for n, m in enumerate(re.finditer(r'\b([tr])\("(.*?)"\)', s, re.S)):
        v = re.findall(STR, '"' + m[2] + '"')
        before = s[:m.start()]
        part = 'عيد الأضحى' if 'val adha' in before[-4000:] and before.rfind('val adha') > before.rfind('val fitr') else 'عيد الفطر' if 'val fitr' in before else 'رمضان'
        head('%s: %s (%s)' % (part, v[0], 'أسئلة' if m[1] == 't' else 'ألغاز'))
        v = v[1:]; step = 6 if m[1] == 't' else 3
        assert len(v) % step == 0, v
        for k in range(0, len(v), step):
            add('ن%d-%d' % (n + 1, k // step + 1), v[k], v[k + 1], v[k + 2:k + 5] if step == 6 else [], v[k + step - 1])

def stories():
    s = read('Heritage.kt') + read('HeritageWorld.kt')
    found = [(m[1], m[2], m[3]) for m in re.finditer(r'\n        Site\("([^"]+)", "([^"]+)", true, \d+, listOf\((.*?)\n        \)\)', s, re.S)]
    found += [(m[1], m[2], m[3]) for m in re.finditer(r'\n        s\("([^"]+)", "([^"]+)", \d+,(.*?)\n(?=        (?:[sb]\(|//)|    \))', s, re.S)]
    n = 0
    for _, name, body in found:
        if not re.search('جامع|الجامع|مسجد|المسجد|صومعة|ملوية|منصورة', name): continue
        v = re.findall(STR, body); assert len(v) % 3 == 0, (name, len(v))
        n += 1; head(name)
        for k in range(0, len(v), 3):
            total['ق'] = total.get('ق', 0) + 1
            out.append('- [ ] **ق%d-%d** %s' % (n, k // 3 + 1, v[k])); out.append('  - التشويق: %s' % v[k + 1]); out.append('  - القصة: %s' % v[k + 2])

def sayings():
    out.append('')
    for i, c in enumerate(load('puzzles')['proverbs']):
        t = ' '.join(c['words'])
        if 'الحديث' in c['note'] or t in ('اطلب العلم ولو في الصين', 'النظافة من الإيمان', 'خير الأمور أوسطها', 'الوحدة خير من جليس السوء', 'السكوت من ذهب'):
            total['ح'] = total.get('ح', 0) + 1
            out.append('- [ ] **ح%d** «%s» — المكتوب في اللعبة: %s (%s)' % (i + 1, t, c['note'], place('proverb', i)))

def section(t, f, *a):
    out.extend(['', '## ' + t]); n = sum(total.values()); at = len(out)
    f(*a); out.insert(at, '\nعدد البنود: %d' % (sum(total.values()) - n))

section('1. أسئلة رمضان والعيدين', seasons)
section('2. المسابقات الدينية', contests, 'A')
section('3. الألغاز الدينية', riddles, 'A')
def attic():
    out.append('')
    for i, r in enumerate(load('attic')['riddles']): add('ع%d' % (i + 1), r['q'], r['a'], [], r['note'])
section('4. ألغاز العلّية', attic)
section('5. أسئلة تحدي الأصدقاء الدينية', friends, 'A')
section('6. أحاديث وأقوال في «اكشف الحكمة»', sayings)
section('7. قصص المساجد', stories)
def past():
    contests('B'); riddles('B'); friends('B')
section('8. تاريخ ومعالم إسلامية (أولوية أقل)', past)
quotes = sum('📖' in x for x in out); n = sum(total.values())

INTRO = '''# مراجعة المحتوى الديني في «قصر شرارة»

هذا الملف مستخرج من بيانات اللعبة نفسها، ليراجعه مختص في العلوم الشرعية قبل النشر. فيه **%d بندًا**، منها **%d** تحمل العلامة 📖.

## طريقة المراجعة

- ضع `[x]` بدل `[ ]` أمام البند الصحيح.
- إذا كان في البند خطأ، اكتب تحته سطرًا يبدأ بـ «تصحيح:».
- لكل بند رمز (مثل م4-1)، فيكفي إرسال الرمز مع التصحيح.
- 📖 تعني أن البند يبدو أنه يقتبس آية أو حديثًا أو ذكرًا، فالمطلوب مطابقة النص والتخريج حرفًا حرفًا. وُضعت العلامة آليًا، فقد تفوت بعض البنود.
- النص بلا تشكيل كامل في أكثر المواضع. إن رأى المراجع أن آية يجب أن تُشكّل أو تُحذف فليكتب ذلك.

## ابدأ بهذه البنود

ملاحظات ظهرت أثناء إعداد الملف. هي أسئلة للمختص وليست أحكامًا، ولم يتغيّر شيء منها في اللعبة:

%s
''' 
T = load('trivia')
def code(part):
    for i, l in enumerate(T):
        for k, q in enumerate(l['qs']):
            if part in q['q']: return 'م%d-%d' % (i + 1, k + 1)
    raise SystemExit('not found: ' + part)
def rid(part):
    for i, l in enumerate(load('quiz')):
        for k, r in enumerate(l['riddles']):
            if part in strip(r['q']): return 'ل%d-%d' % (i + 1, k + 1)
    raise SystemExit('not found: ' + part)
def say(t): return 'ح%d' % (1 + [' '.join(c['words']) for c in load('puzzles')['proverbs']].index(t))
first = [
    (code('في أي شهر هجري فرض الصيام'), 'السؤال ملتبس: الجواب في اللعبة «رمضان»، والمشهور أن فرض الصيام نزل في شعبان من السنة الثانية، و«شعبان» معروض جوابًا خاطئًا. وفي أسئلة رمضان الجديدة شرح يقول إنه فُرض في شعبان.'),
    (code('ما نقص مال من'), 'النص المعروف في صحيح مسلم: «ما نقصت صدقة من مال»، وصيغة اللعبة مختلفة.'),
    (code('كم عدد أسماء الله الحسنى'), 'هل يُفهم من السؤال حصر الأسماء في تسعة وتسعين؟ قد تحتاج الصياغة إلى تعديل.'),
    (code('كم سنة لبث أهل الكهف'), 'للمفسرين كلام في هذه المدة. هل تكفي الصياغة الحالية؟'),
    (code('ماذا ثبت عليه الإمام أحمد') + ' و' + code('في عهد أي خليفة بدأت محنة'), 'مسألة عقدية دقيقة، وأحد الاختيارات الخاطئة يذكر القول المخالف. هل تناسب لعبة للجميع؟'),
    (code('كم عدد بنات النبي'), 'هل يلزم ذكر أن في المسألة خلافًا عند بعض المسلمين؟'),
    (code('ما معنى «أمهات المؤمنين»') + ' و' + rid('طهارة كبرى'), 'هل الصياغة مناسبة للأطفال؟'),
    ('، '.join([rid('وما أرسلناك'), rid('إن الله يأمر'), rid('يؤتي'), rid('لئن')]), 'ألغاز يكمل فيها اللاعب كلمة من آية، والحروف تظهر في عجلة. هل يليق هذا بالنص القرآني؟'),
    (rid('لئن'), 'اللغز يقول إن الآية «لئن شكرتم لأزيدنكم» قيلت «لأهل سبأ وغيرهم»، وهي في سورة إبراهيم (7) في سياق خطاب موسى عليه السلام لقومه. يبدو أن النسبة تحتاج إلى تصحيح.'),
    (say('اطلب العلم ولو في الصين'), 'مشتهر على أنه حديث، وقد ضعّفه أهل العلم. اللعبة تصفه بأنه «قول مشهور» فقط. هل يبقى؟'),
    (say('النظافة من الإيمان'), 'مشتهر على أنه حديث. اللعبة تصفه بأنه «قول مشهور». هل يبقى؟'),
    (say('تميط الأذى عن الطريق صدقة') + ' و' + say('الدال على الخير كفاعله'), 'المطلوب مطابقة اللفظ والتخريج.'),
]
text = INTRO % (n, quotes, '\n'.join('- [ ] **%s**: %s' % f for f in first)) + '\n'.join(out) + '\n'
os.makedirs(os.path.dirname(OUT), exist_ok=True)
open(OUT, 'w', encoding='utf-8').write(text)
print(n, quotes, total, len(text))
