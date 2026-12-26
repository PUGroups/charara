"""The sayings of the countries added after the Levant: authentic hadiths and well-known proverbs only, no verses.
Same shape as PROVERBS in tools/make-puzzles.py: key -> (the saying, its words, icons, indexes of the words that are given, note).
The letters of the words that are not given must add up to a grid size (see SHAPES in tools/make-countries.py).
Religious content needs a review by someone qualified before the game is published."""

PROVERBS_DIN = {
    # --- hadiths
    "nasiha": ("الدين النصيحة", ["الدين", "النصيحة"], ["crescent", "speech"], [], "من الحديث الشريف (رواه مسلم)"),
    "kalima": ("الكلمة الطيبة صدقة", ["الكلمة", "الطيبة", "صدقة"], ["speech", "heart", "gem"], [], "من الحديث الشريف (متفق عليه)"),
    "tahur": ("الطهور شطر الإيمان", ["الطهور", "شطر", "الإيمان"], ["drop", "sun", "mosque"], [], "من الحديث الشريف (رواه مسلم)"),
    "darar": ("لا ضرر ولا ضرار", ["لا", "ضرر", "ولا", "ضرار"], ["shield", "scale"], [], "من الحديث الشريف (رواه ابن ماجه وهو حديث حسن)"),
    "ittaqi": ("وخالق الناس بخلق حسن", ["وخالق", "الناس", "بخلق", "حسن"], ["heart", "sparkle", "sun"], [1], "من الحديث الشريف (رواه الترمذي وهو حديث حسن)"),
    "rahimun": ("ارحموا من في الأرض يرحمكم من في السماء", ["ارحموا", "من", "في", "الأرض", "يرحمكم", "من", "في", "السماء"], ["heart", "sprout", "cloud"], [1, 2, 6], "من الحديث الشريف (رواه أبو داود والترمذي)"),
    "ghashana": ("من غشنا فليس منا", ["من", "غشنا", "فليس", "منا"], ["scale", "cross"], [3], "من الحديث الشريف (رواه مسلم)"),
    "sadaqa": ("ما نقصت صدقة من مال", ["ما", "نقصت", "صدقة", "من", "مال"], ["chest", "gem", "sprout"], [], "من الحديث الشريف (رواه مسلم)"),
    "khayrukum": ("خيركم من تعلم القرآن وعلمه", ["خيركم", "من", "تعلم", "القرآن", "وعلمه"], ["book", "sprout", "lamp"], [1], "من الحديث الشريف (رواه البخاري)"),
    # --- ordinary proverbs (they took the place of verses, which are not to be scattered in a puzzle; the keys are the old ones)
    "sabirin": ("من تأنى نال ما تمنى", ["من", "تأنى", "نال", "ما", "تمنى"], ["hourglass", "trophy"], [], "مثل معروف"),
    "zidni": ("الصدق منجاة", ["الصدق", "منجاة"], ["shield", "speech"], [], "مثل معروف"),
    "iqra": ("رب أخ لك لم تلده أمك", ["رب", "أخ", "لك", "لم", "تلده", "أمك"], ["heart", "speech"], [], "مثل معروف"),
    "walidayn": ("من سار على الدرب وصل", ["من", "سار", "على", "الدرب", "وصل"], ["compass", "map", "trophy"], [], "مثل معروف"),
    "usr": ("خير الكلام ما قل ودل", ["خير", "الكلام", "ما", "قل", "ودل"], ["speech", "scale"], [], "مثل معروف"),
    "tahzan": ("لكل مجتهد نصيب", ["لكل", "مجتهد", "نصيب"], ["mountain", "trophy"], [], "مثل معروف"),
    "dhikrak": ("في الحركة بركة", ["في", "الحركة", "بركة"], ["gear", "sprout"], [], "مثل معروف"),
    "istabiqu": ("الوقت من ذهب", ["الوقت", "من", "ذهب"], ["hourglass", "gem"], [], "مثل معروف"),
    "muhsinin": ("العقل السليم في الجسم السليم", ["العقل", "السليم", "في", "الجسم", "السليم"], ["heart", "shield"], [], "مثل معروف"),
    "husna": ("من طلب العلا سهر الليالي", ["من", "طلب", "العلا", "سهر", "الليالي"], ["mountain", "crescent", "book"], [], "مثل معروف"),
    "ahsan": ("أول الغيث قطرة", ["أول", "الغيث", "قطرة"], ["drop", "sprout"], [], "مثل معروف"),
    "fadl": ("من جالس جانس", ["من", "جالس", "جانس"], ["speech", "compass"], [], "مثل معروف"),
}
