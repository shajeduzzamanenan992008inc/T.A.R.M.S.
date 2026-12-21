#!/usr/bin/env python3
"""
T.A.R.M.S. Phase 4 — Compact Banglish / English / Other Language Classifier Trainer.

Model:
  Character 2-4 n-gram TF-L2 features + Multinomial Logistic Regression (pure Kotlin weights).
  Model version: banglish-ngram-lr-v2

Features:
  - Leak-free deduplication & near-duplicate guard across train (70%) / val (15%) / test (15%) splits.
  - Class-balanced loss weighting.
  - Reports honest held-out TEST accuracy, per-class Precision, Recall, F1, macro-F1, and confusion matrix.
  - Optional `--extra-tsv` support for Google Dakshina dataset (CC BY-SA 4.0) or custom chat logs.
    Attribution: If you supply Dakshina TSV data, retain CC BY-SA 4.0 attribution and share-alike obligations.
"""

import argparse
import json
import math
import random
import re
from collections import Counter

MODEL_VERSION = "banglish-ngram-lr-v2"
LABELS = ["BANGLISH", "ENGLISH", "OTHER"]

BANGLISH_SAMPLES = [
    # Informal chat & abbreviations
    "kmn aso", "kmn acho", "kemon aso", "kemon acho", "vlo asi", "bhalo achi",
    "valo asi", "ami vlo asi", "ami bhalo achi", "tmi koi", "tumi kothay",
    "tumi kothay aso", "ki koro", "ki korteso", "ki krts", "ki korcho", "ki khobor",
    "khobor ki", "shob vlo", "sob bhalo", "dhonnobad", "dnbd", "tnx bhai",
    "bhai kmn aso", "vai koi tmi", "dost ki obostha", "mama kmn cholche",
    "ajke bristi hobe", "ajke onek gorom", "kalke dekha hobe", "ekhon ami barite",
    "bhat khaise", "khawa dawa korso", "ghumabo ekhon", "kal office jabo",
    "amar kase taka nai", "eta khub sundor", "onek bhalo laglo", "ami jani na",
    "tui kothay jachis", "amake phone dio", "pore kotha hobe", "thik ase",
    "accha thik ache", "hobe na bhai", "kintu keno", "ki bolteso bujhi nai",
    "asolei tai naki", "ami parbo na", "ektu daraw", "ashchi ami",
    "tomar basha kothay", "amader bari dhaka", "ami bangla bujhi",
    "mon vlo nai", "matha betha kortese", "ratre kotha bolbo",
    "sokal e uthbo", "bikal e ber hobo", "dupur e khabo", "shondhay ashbo",
    "amar nam rahim", "apnar nam ki", "apni kemon achen", "ami valo achi",
    "ekta kotha boli", "shono na ektu", "oi dekho ki hoise", "ar kichu lagbe na",
    "khub kosto lagche", "hashi pacche", "cholo ghurte jai", "bari jaw ekhon",
    "porashona kmn cholche", "exam kobe tomar", "result kobe dibe",
    "kharap lagche", "birokto lagche", "bujhte parchi na", "abar bolo to",
    "aajke chuti ache", "shobai mile jai", "tader sathe kotha bolo",
    "ami bazar e jachhi", "onek din pore dekha", "kobe ashbe bari",
    "kothay thako tumi", "khub khida lagche", "raat onek hoye geche",
    "amr kache somoy nai", "tkr kisu nei bhai", "kisu bujtesi na",
    # Formal Dakshina-style romanized Bengali
    "ami tomay bhalobashi", "bangladesh amader desh", "ekti sundor din",
    "tara skule jacche", "amar baba bajare gechen", "maa ranna korchen",
    "ajker abohawa khub bhalo", "sei chobi ti chomotkar", "boi ta pore dekhlam",
    "shobai eksonge kaj kore", "amra kal grame jabo", "tar kotha shotti chilo",
    "ei rasta ta khub boro", "nodir pare boshe achi", "bristir jol porche",
    "akash e megh koreche", "shokale surjo utheche", "ratri te chad dekha jay",
    "ami gaan shunte pochondo kori", "se bhalo kobita lekhe",
    "ekhane onek gach ache", "phuler gondho khub mishti", "chhatro ra class e ache",
    "shikhok amader porachen", "daktar osudh diyechen", "amar bandhobi asche",
    "khaborer kagoj porchi", "cha khete bhalo lage", "mitha kotha bolo na",
    "shotti kotha bolte hobe", "kacher manush der kotha vabo",
    "shokal bela pakhi dake", "gramer bari khub shanti", "desher manush bhalo thakuk",
    "boi pora amar shokh", "shondha bela ghore firechi", "ami tomar kotha mone rakhbo",
    # Device-control Banglish commands (formal, informal, abbreviated, misspelled)
    "blutooth on koro", "blututh on kro", "blu tut on kore dao", "blutooth bondho koro",
    "wifi on koro", "wifi bondo koro", "wifai on kro", "wifai bondho koro",
    "torch jalau", "torch jalao", "torch off kro", "alo bondho koro", "alo barao",
    "flashlight chalu koro", "light ta nibhao", "brightnes komao", "brightnes barao",
    "foner brightnes komao", "foner status bolo", "phone er obostha bolo",
    "volum 50 parsant", "volume barao", "volume komao", "awaj komao", "sound barao",
    "yt kholo", "yt search koro", "youtub open kro", "youtube khuje dao",
    "chrome ta ber koro", "chrome khule dao", "whatsapp kholo", "whatsap open kro",
    "fb open koro", "facebook uninstall koro", "facebook uninstall korte chai",
    "whatsapp install koro", "play store e whatsapp install korte chai",
    "calculator kholo", "installed app gula dekhao", "app gula dekhao",
    "app khuje dao", "app ta khuje dao", "screen shere koro", "screen share bondho koro",
    "battery koto ache", "charge koto percent", "storage koto khali ache",
    "memory koto ache", "ager command abar koro", "abr koro", "phone lock koro",
    "home e jao", "pechone jao", "niche scroll koro", "upore scroll koro",
    "auto rotate on koro", "rotation bondho koro", "settings kholo",
    "hotspot on koro", "mobile data chalu koro", "dark mode dao",
    "amake help koro", "ki ki command ache", "command history dekhao",
    "online acho naki", "emergency bondho koro", "amake janao",
    "etate click koro", "ekhane tap koro", "eita bondho kore dao",
    "batery koto baki", "stroage khali koto", "setings e jao",
    "tmi ki online aso", "ei app ta khule dao", "ota ber kore dao",
    "amar phone ta lock kore dao", "display r alo komaw", "awaj bondo koro",
    "net chalu koro", "wifi ta chalu koro", "bluetooth ta off koro",
    "na chrome kholo", "aro komao", "aro barao", "bot disconnect koro",
    "youtube bandho koro", "battery koto percent ache", "storage ta dekhao",
    "amake sahajjo koro", "brightness ta ektu komao", "volume aro barau",
]

ENGLISH_SAMPLES = [
    # Everyday English chat
    "how are you", "i am doing good", "where are you now", "what are you doing",
    "thank you very much", "thanks a lot", "see you tomorrow", "good morning everyone",
    "good night sleep well", "have a nice day", "please call me later",
    "i will be there soon", "can you help me with this", "i do not know yet",
    "that sounds really great", "let me check and reply", "sorry i missed your call",
    "happy birthday to you", "congratulations on your success", "what time is the meeting",
    "i am going home now", "have you had lunch yet", "the weather is very hot today",
    "it is raining outside", "please send me the location", "wait a minute please",
    "never mind it is fine", "of course i can do that", "no problem at all",
    "let us meet this weekend", "did you watch that movie", "i am feeling tired today",
    "this food tastes amazing", "how much does this cost", "where did you buy this",
    "please speak slowly", "i need some more time", "everything is ready now",
    "who is coming tonight", "why did you leave early", "when does the flight depart",
    "we are almost there", "take care of yourself", "best wishes for your exam",
    "could you repeat that sentence", "i completely agree with you",
    "let us start the discussion", "please review the document",
    "the server is running smoothly", "thanks for the quick update",
    "i will finish it before evening", "she works at a software company",
    "they traveled across the country", "he reads books every night",
    "children are playing in the park", "coffee shop opens at eight",
    "remember to bring your umbrella", "traffic was heavy this morning",
    "our team won the match", "this jacket fits perfectly",
    "water is very cold", "turn left at the next corner",
    "close the window before leaving", "clean your desk after work",
    "the library closes at six", "my phone battery is dying",
    "forgot my keys inside", "booking confirmed for friday",
    "shipment arrived yesterday", "receipt attached in email",
    "dinner is ready on the table", "please update your schedule",
    "working from home today", "flight delayed by two hours",
    "send the invoice tomorrow", "nice to meet you again",
    "are you free this afternoon", "please reply when possible",
    "watching the news right now", "heading to the airport soon",
    # English Android / T.A.R.M.S. commands (including minor typos)
    "turn on bluetooth", "turn off bluetooth", "enable bluetooth settings",
    "turn on wifi", "turn off wifi", "disable wifi now", "open wifi settings",
    "set volume to 50 percent", "increase the volume", "decrease media volume",
    "mute the ringtone", "unmute alarm sound", "set brightness to 80 percent",
    "reduce screen brightness", "turn on flashlight", "turn off the torch",
    "open youtube", "launch chrome browser", "open whatsapp", "open calculator",
    "search for youtube app", "find chrome application", "show installed apps",
    "list all installed applications", "install whatsapp from play store",
    "open play store for telegram", "uninstall facebook app", "remove instagram",
    "start screen sharing", "stop screen share", "check battery level",
    "check storage space", "show device diagnostics", "phone status report",
    "check permission status", "connection status", "show command history",
    "repeat last command", "emergency stop now", "lock my phone",
    "go back", "go home", "open recent apps", "open notification panel",
    "open quick settings", "scroll down", "scroll up", "swipe left",
    "tap 540 960", "enable auto rotate", "disable screen rotation",
    "open dark mode settings", "open hotspot settings", "open mobile data",
    "open do not disturb", "open airplane mode settings", "set screen timeout to 60s",
    "open battery saver settings", "open app permissions for chrome",
    "show app details for youtube", "check if online", "help commands",
    "what commands do you support", "set alarm volume to 70", "lower brightness please",
    "brightness up", "volume down", "volume full", "brightness minimum",
    "switch on the light", "switch off the flashlight", "open general settings",
    "check available memory", "show system health", "battery temperature check",
    "cancel screen share", "disable auto rotation", "enable rotation",
    "disconnect telegram bot", "disconnect now", "show available storage",
]

OTHER_SAMPLES = [
    # Hindi / Hinglish (close Latin-script neighbor)
    "kya haal hai", "aap kaise ho", "main theek hoon", "mera naam raj hai",
    "mujhe paani chahiye", "bhai kahan ho", "ghar kab aaoge", "khana kha liya kya",
    "yeh bahut accha hai", "samajh nahi aaya", "kal milte hain", "shukriya dost",
    "thoda intezar karo", "mera phone charge karo", "awaaz kam karo bhai",
    "roshni badhao", "namaste ji kaise hain", "bahut dhanyavaad",
    "abhi kaam kar raha hoon", "mujhe neend aa rahi hai", "kitne baje hain",
    "aaj mausam accha hai", "paise nahi hain mere paas", "ghar ja raha hoon",
    "kuch samajh nahi aa raha", "yahan aao jaldi", "wo kya kar raha hai",
    "sab kuch theek hai", "acha laga tumse milkar", "phir milenge",
    "kripya madad kijiye", "iska matlab kya hai", "kya kar rahe ho",
    "abhi nahi baad mein", "tumhara ghar kahan hai", "mera dil khush hai",
    "ek minute ruko bhai", "wifi band kar do", "bluetooth chalu kar do",
    "battery kitni bachi hai", "app khol do bhai", "awaj badha do",
    "chalo ghar chalte hain", "kitna time lagega", "mujhe batao kya hua",
    "tera phone kahan hai", "suno meri baat", "baad mein call karna",
    "bahar barish ho rahi hai", "mujhe bhook lagi hai", "chutti kab hai",
    "dost kaise chal raha hai", "kab tak pahunchoge", "mujhe kuch chahiye",
    # Spanish
    "hola como estas", "buenos dias amigo", "muchas gracias por todo",
    "donde estas ahora", "quiero agua por favor", "hasta manana",
    "me gusta esta musica", "no entiendo nada", "que hora es",
    "necesito ayuda con esto", "todo esta bien", "buenas noches",
    "voy para mi casa", "cuanto cuesta esto", "lo siento mucho",
    "como te llamas amigo", "nos vemos pronto", "feliz cumpleanos",
    # French
    "bonjour comment allez vous", "merci beaucoup mon ami", "je ne sais pas",
    "ou est la gare", "bonne nuit a demain", "je voudrais de leau",
    "tres bien merci", "comment tu tappelles", "a bientot",
    "excusez moi sil vous plait", "il fait beau aujourdhui", "je suis fatigue",
    "nous allons au cinema", "cest tres interessant", "parlez lentement",
    "bonjour mon ami", "au revoir a demain", "je comprends bien",
    # Portuguese
    "bom dia tudo bem", "muito obrigado amigo", "onde voce esta agora",
    "nao entendi isso", "ate amanha", "eu gosto muito disso",
    "preciso de ajuda", "boa noite", "quanto custa isso",
    "estou indo para casa", "voce fala portugues", "tudo certo por aqui",
    "com licenca por favor", "muito bom trabalho", "nos encontramos hoje",
    # German
    "guten morgen wie geht es dir", "danke schon sehr nett", "ich weiss es nicht",
    "wo bist du gerade", "bis morgen", "entschuldigung bitte",
    "das ist sehr gut", "ich bin zu hause", "kannst du mir helfen",
    "gute nacht schlaf gut", "es regnet heute", "wie spat ist es",
    "alles klar danke", "woher kommst du", "ich verstehe nicht",
    # Indonesian / Malay
    "selamat pagi apa kabar", "terima kasih banyak", "saya tidak tahu",
    "kamu di mana sekarang", "sampai jumpa besok", "tolong bantu saya",
    "makanan ini sangat enak", "saya mau pulang", "berapa harganya",
    "sudah makan belum", "baik baik saja", "selamat malam",
    "dimana rumah kamu", "tidak apa apa", "selamat siang",
    # Turkish
    "merhaba nasilsin", "cok tesekkur ederim", "iyiyim sen nasilsin",
    "neredesin simdi", "gorusuruz yarin", "bilmiyorum",
    "lutfen yardim et", "bugun hava cok guzel", "iyi geceler",
    "ne kadar bu", "eve gidiyorum", "anlamadim",
    # Romanized Arabic
    "marhaba keef halak", "shukran habibi", "inshallah bukra",
    "ana bkhair alhamdulillah", "wain inta alheen", "sabah alkhair",
    "masaa alkhair", "mafi mushkila", "yalla nemshi",
    "ana ma afham", "keef el hal", "tayyib khalas",
]

REPEATED_CHAR_RE = re.compile(r"([a-z])\1{2,}")
NON_LATIN_TOKEN_RE = re.compile(r"[^a-z0-9\s]")
WS_RE = re.compile(r"\s+")


def normalize_text(text: str) -> str:
    t = text.lower()
    t = NON_LATIN_TOKEN_RE.sub(" ", t)
    t = WS_RE.sub(" ", t).strip()
    tokens = []
    for tok in t.split(" "):
        if not tok:
            continue
        if len(tok) >= 3:
            tok = REPEATED_CHAR_RE.sub(r"\1", tok)
        tokens.append(tok)
    return " ".join(tokens)


def token_set(text: str) -> set[str]:
    return set(normalize_text(text).split())


def is_near_duplicate(a: set[str], b: set[str], threshold: float = 0.85) -> bool:
    if not a or not b:
        return False
    inter = len(a & b)
    union = len(a | b)
    return (inter / union) >= threshold


def dedupe_and_group(items: list[tuple[str, int]]) -> list[tuple[str, int]]:
    """Deduplicates exact normalized texts and removes near-duplicate leakage across items."""
    seen_sets: list[tuple[set[str], int]] = []
    kept: list[tuple[str, int]] = []
    for text, label in items:
        ts = token_set(text)
        if not ts:
            continue
        dup = False
        for prev_ts, _ in seen_sets:
            if is_near_duplicate(ts, prev_ts, threshold=0.88):
                dup = True
                break
        if not dup:
            seen_sets.append((ts, label))
            kept.append((text, label))
    return kept


def extract_ngrams(text: str) -> dict[str, float]:
    norm = normalize_text(text)
    if not norm:
        return {}
    counts: Counter[str] = Counter()
    for word in norm.split(" "):
        if word.isdigit():
            continue
        padded = f"<{word}>"
        n = len(padded)
        for k in (2, 3, 4):
            if n < k:
                continue
            for i in range(n - k + 1):
                counts[padded[i : i + k]] += 1
    if not counts:
        return {}
    norm_l2 = math.sqrt(sum(v * v for v in counts.values()))
    return {k: v / norm_l2 for k, v in counts.items()}


def softmax(logits: list[float]) -> list[float]:
    m = max(logits)
    exps = [math.exp(x - m) for x in logits]
    s = sum(exps)
    return [e / s for e in exps]


def load_extra_tsv(path: str) -> list[tuple[str, int]]:
    rows = []
    label_to_idx = {lbl: i for i, lbl in enumerate(LABELS)}
    with open(path, "r", encoding="utf-8") as f:
        for line in f:
            parts = line.rstrip("\n").split("\t", 1)
            if len(parts) != 2:
                continue
            lbl, text = parts[0].strip().upper(), parts[1].strip()
            if lbl in label_to_idx and text:
                rows.append((text, label_to_idx[lbl]))
    return rows


def check_split_leakage(train_items, other_items, threshold: float = 0.85) -> int:
    train_sets = [token_set(t) for t, _ in train_items]
    leaks = 0
    for t, _ in other_items:
        ts = token_set(t)
        if any(is_near_duplicate(ts, tr, threshold=threshold) for tr in train_sets):
            leaks += 1
    return leaks


def evaluate(W, b, featurize, items):
    num_classes = len(LABELS)
    conf = [[0] * num_classes for _ in range(num_classes)]
    correct = 0
    for text, y in items:
        feats = featurize(text)
        logits = [b[c] + sum(W[c][i] * v for i, v in feats.items()) for c in range(num_classes)]
        pred = max(range(num_classes), key=lambda c: logits[c])
        conf[y][pred] += 1
        if pred == y:
            correct += 1
    acc = correct / max(1, len(items))
    per_class = {}
    f1s = []
    for c, lbl in enumerate(LABELS):
        tp = conf[c][c]
        fp = sum(conf[r][c] for r in range(num_classes) if r != c)
        fn = sum(conf[c][k] for k in range(num_classes) if k != c)
        prec = tp / max(1, tp + fp)
        rec = tp / max(1, tp + fn)
        f1 = (2 * prec * rec / (prec + rec)) if (prec + rec) > 0 else 0.0
        per_class[lbl] = {"precision": prec, "recall": rec, "f1": f1, "support": tp + fn}
        f1s.append(f1)
    return {
        "accuracy": acc,
        "correct": correct,
        "total": len(items),
        "macro_f1": sum(f1s) / len(f1s),
        "per_class": per_class,
        "confusion_matrix": conf,
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--extra-tsv", action="append", default=[])
    parser.add_argument("--max-features", type=int, default=800)
    parser.add_argument("--epochs", type=int, default=300)
    parser.add_argument("--lr", type=float, default=3.2)
    parser.add_argument("--l2", type=float, default=0.00015)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--export-json", default="")
    parser.add_argument(
        "--out",
        default="app/src/main/java/com/tarms/app/intelligence/lid/BanglishModelWeights.kt",
    )
    args = parser.parse_args()

    raw_dataset = (
        [(t, 0) for t in BANGLISH_SAMPLES]
        + [(t, 1) for t in ENGLISH_SAMPLES]
        + [(t, 2) for t in OTHER_SAMPLES]
    )
    for tsv_path in args.extra_tsv:
        raw_dataset.extend(load_extra_tsv(tsv_path))

    dataset = dedupe_and_group(raw_dataset)
    removed_dups = len(raw_dataset) - len(dataset)

    rng = random.Random(args.seed)
    # Stratified 70 / 15 / 15 train / val / held-out test split
    train_data, val_data, test_data = [], [], []
    for c in range(len(LABELS)):
        cls_items = [item for item in dataset if item[1] == c]
        rng.shuffle(cls_items)
        n_tr = int(len(cls_items) * 0.70)
        n_va = int(len(cls_items) * 0.15)
        train_data.extend(cls_items[:n_tr])
        val_data.extend(cls_items[n_tr : n_tr + n_va])
        test_data.extend(cls_items[n_tr + n_va :])

    val_leaks = check_split_leakage(train_data, val_data, threshold=0.85)
    test_leaks = check_split_leakage(train_data, test_data, threshold=0.85)

    # Feature selection strictly from train_data (zero leakage!)
    doc_freq: Counter[str] = Counter()
    class_df = [Counter() for _ in range(len(LABELS))]
    for text, y in train_data:
        feats = extract_ngrams(text)
        for ng in feats:
            doc_freq[ng] += 1
            class_df[y][ng] += 1

    cls_counts = [sum(1 for _, y in train_data if y == c) for c in range(len(LABELS))]

    def feature_score(ng: str) -> float:
        if doc_freq[ng] < 2:
            return 0.0
        rates = [class_df[c][ng] / max(1, cls_counts[c]) for c in range(len(LABELS))]
        mean_r = sum(rates) / len(rates)
        var = sum((r - mean_r) ** 2 for r in rates)
        peak = max(rates)
        return (peak - mean_r) * math.sqrt(doc_freq[ng]) + var * 2.0

    selected_ngrams = sorted(
        [ng for ng in doc_freq if feature_score(ng) > 0.0],
        key=feature_score,
        reverse=True,
    )[: args.max_features]

    vocab = {ng: i for i, ng in enumerate(selected_ngrams)}
    num_features = len(selected_ngrams)
    num_classes = len(LABELS)

    def featurize(text: str) -> dict[int, float]:
        raw = extract_ngrams(text)
        return {vocab[ng]: val for ng, val in raw.items() if ng in vocab}

    def train_model(items):
        vec_items = [(featurize(t), y) for t, y in items]
        W = [[0.0] * num_features for _ in range(num_classes)]
        b = [0.0] * num_classes
        n = len(vec_items)
        item_counts = [sum(1 for _, y in vec_items if y == c) for c in range(num_classes)]
        class_weight = [n / (num_classes * max(1, cnt)) for cnt in item_counts]
        for epoch in range(args.epochs):
            lr = args.lr / (1.0 + 0.02 * epoch)
            grad_W = [[0.0] * num_features for _ in range(num_classes)]
            grad_b = [0.0] * num_classes
            for feats, y in vec_items:
                cw = class_weight[y]
                logits = [b[c] + sum(W[c][i] * v for i, v in feats.items()) for c in range(num_classes)]
                probs = softmax(logits)
                for c in range(num_classes):
                    err = (probs[c] - (1.0 if c == y else 0.0)) * cw
                    grad_b[c] += err
                    for i, v in feats.items():
                        grad_W[c][i] += err * v
            inv_n = 1.0 / n
            for c in range(num_classes):
                b[c] -= lr * (grad_b[c] * inv_n)
                for i in range(num_features):
                    W[c][i] -= lr * (grad_W[c][i] * inv_n + args.l2 * W[c][i])
        return W, b

    # 1. Train on train_data only, report val and held-out test metrics
    eval_W, eval_b = train_model(train_data)
    val_metrics = evaluate(eval_W, eval_b, featurize, val_data)
    test_metrics = evaluate(eval_W, eval_b, featurize, test_data)

    print(f"Model version: {MODEL_VERSION}")
    print(f"Raw={len(raw_dataset)}, Deduped={len(dataset)} (removed={removed_dups})")
    print(f"Splits: train={len(train_data)}, val={len(val_data)}, test={len(test_data)}")
    print(f"Near-duplicate leaks (Jaccard>=0.85): val={val_leaks}, test={test_leaks}")
    print(f"Vocab={num_features}")
    print(f"VAL  acc={val_metrics['correct']}/{val_metrics['total']} ({val_metrics['accuracy']*100:.1f}%) macroF1={val_metrics['macro_f1']*100:.1f}%")
    print(f"TEST acc={test_metrics['correct']}/{test_metrics['total']} ({test_metrics['accuracy']*100:.1f}%) macroF1={test_metrics['macro_f1']*100:.1f}%")
    for lbl in LABELS:
        m = test_metrics["per_class"][lbl]
        print(f"  TEST {lbl:8s}: P={m['precision']:.3f} R={m['recall']:.3f} F1={m['f1']:.3f} (n={m['support']})")
    print(f"  Confusion matrix (rows=true, cols=pred {LABELS}): {test_metrics['confusion_matrix']}")

    # 2. Refit production weights on train+val (keeping test untouched for verification!)
    final_W, final_b = train_model(train_data + val_data)
    final_test_metrics = evaluate(final_W, final_b, featurize, test_data)
    print(f"FINAL(train+val) -> TEST acc={final_test_metrics['correct']}/{final_test_metrics['total']} ({final_test_metrics['accuracy']*100:.1f}%) macroF1={final_test_metrics['macro_f1']*100:.1f}%")

    def round_w(x: float) -> float:
        return round(x, 3)

    if args.export_json:
        with open(args.export_json, "w", encoding="utf-8") as jf:
            json.dump(
                {
                    "model_version": MODEL_VERSION,
                    "labels": LABELS,
                    "vocab": selected_ngrams,
                    "bias": [round_w(x) for x in final_b],
                    "weights": [[round_w(x) for x in row] for row in final_W],
                    "metrics": {
                        "val": val_metrics,
                        "test_train_only": test_metrics,
                        "test_train_plus_val": final_test_metrics,
                        "near_duplicate_leaks": {"val": val_leaks, "test": test_leaks},
                    },
                },
                jf,
                indent=2,
            )

    lines = [
        "package com.tarms.app.intelligence.lid",
        "",
        "/**",
        " * Generated by scripts/train_banglish_lid.py.",
        f" * Model version: {MODEL_VERSION}",
        " * Compact character 2-4 n-gram multinomial logistic regression weights for",
        " * offline classification of Latin-script text into BANGLISH / ENGLISH / OTHER.",
        " *",
        f" * Vocab: {num_features} n-grams | Splits: train={len(train_data)}, val={len(val_data)}, test={len(test_data)} (removed {removed_dups} near-dups)",
        f" * Near-duplicate leakage (Jaccard>=0.85): val={val_leaks}, test={test_leaks}",
        f" * Held-out TEST (train+val fit): {final_test_metrics['correct']}/{final_test_metrics['total']} ({final_test_metrics['accuracy']*100:.1f}%), macro-F1={final_test_metrics['macro_f1']*100:.1f}%",
        " */",
        "internal object BanglishModelWeights {",
        f'    const val MODEL_VERSION: String = "{MODEL_VERSION}"',
        "",
        "    val NGRAM_INDEX: Map<String, Int> = mapOf(",
    ]
    for i in range(0, len(selected_ngrams), 6):
        chunk = selected_ngrams[i : i + 6]
        pairs = ", ".join(f'"{ng}" to {i + j}' for j, ng in enumerate(chunk))
        lines.append(f"        {pairs},")
    lines.append("    )")
    lines.append("")
    lines.append(f"    val BIAS: FloatArray = floatArrayOf({', '.join(f'{round_w(x)}f' for x in final_b)})")
    lines.append("")
    for c, lbl in enumerate(LABELS):
        lines.append(f"    val WEIGHTS_{lbl}: FloatArray = floatArrayOf(")
        row = final_W[c]
        for i in range(0, len(row), 10):
            chunk = row[i : i + 10]
            lines.append("        " + ", ".join(f"{round_w(x)}f" for x in chunk) + ",")
        lines.append("    )")
        lines.append("")
    lines.append("}")
    lines.append("")

    with open(args.out, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))
    print(f"Wrote {args.out}")


if __name__ == "__main__":
    main()
