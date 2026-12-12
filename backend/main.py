
from pathlib import Path
import unicodedata

import joblib
import pandas as pd

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field


# ============================================================
# 1. BACKEND CONFIGURATION
# ============================================================

BASE_DIR = Path(__file__).resolve().parent

DECISION_TREE_PATH = (
    BASE_DIR / "Miftah_Ul_Qiraat_Decision_Tree_Depth12.pkl"
)

KMEANS_PATH = (
    BASE_DIR / "Miftah_Ul_Qiraat_KMeans_Model.pkl"
)

SCALER_PATH = (
    BASE_DIR / "Miftah_Ul_Qiraat_KMeans_Scaler.pkl"
)


# ============================================================
# 2. LOAD TRAINED MODELS
# ============================================================

try:
    decision_tree = joblib.load(DECISION_TREE_PATH)
    kmeans_model = joblib.load(KMEANS_PATH)
    kmeans_scaler = joblib.load(SCALER_PATH)

    print("All ML models loaded successfully.")

except Exception as error:
    raise RuntimeError(
        f"Could not load ML models: {error}"
    ) from error


# ============================================================
# 3. FASTAPI APPLICATION
# ============================================================

app = FastAPI(
    title="Miftah-ul-Qiraat API",
    description=(
        "AI-powered Tajweed classification "
        "and learner performance clustering."
    ),
    version="1.0.0"
)


# ============================================================
# 4. DECISION TREE FEATURE CONFIGURATION
# ============================================================

DECISION_TREE_FEATURES = [
    "Annotated_Letters",
    "Previous_Letter",
    "Next_Letter",
    "Letter_Count",
    "Mark_Count",
    "Space_Count",
    "Has_Noon",
    "Has_Meem",
    "Has_Beh",
    "Has_Lam",
    "Has_Ra",
    "Has_Qaf",
    "Has_Ta",
    "Has_Dal",
    "Has_Jeem",
    "Has_Shadda",
    "Has_Sukun",
    "Has_Fathatan",
    "Has_Dammatan",
    "Has_Kasratan",
    "Has_Fatha",
    "Has_Damma",
    "Has_Kasra",
    "Has_Quranic_Meem_Mark"
]


# ============================================================
# 5. K-MEANS FEATURE CONFIGURATION
# ============================================================

KMEANS_FEATURES = [
    "Ikhfa_Accuracy",
    "Iqlab_Accuracy",
    "Idghaam_No_Ghunnah_Accuracy",
    "Idghaam_Ghunnah_Accuracy",
    "Ikhfa_Shafawi_Accuracy",
    "Idghaam_Shafawi_Accuracy",
    "Ghunnah_Accuracy",
    "Qalqalah_Accuracy"
]

CLUSTER_LABELS = {
    0: "Advanced",
    1: "Beginner",
    2: "Intermediate"
}


# ============================================================
# 6. DECISION TREE INPUT MODELS
# ============================================================

class TajweedInput(BaseModel):

    Annotated_Letters: str
    Previous_Letter: str
    Next_Letter: str

    Letter_Count: float = Field(ge=0)
    Mark_Count: float = Field(ge=0)
    Space_Count: float = Field(ge=0)

    Has_Noon: int = Field(ge=0, le=1)
    Has_Meem: int = Field(ge=0, le=1)
    Has_Beh: int = Field(ge=0, le=1)
    Has_Lam: int = Field(ge=0, le=1)
    Has_Ra: int = Field(ge=0, le=1)
    Has_Qaf: int = Field(ge=0, le=1)
    Has_Ta: int = Field(ge=0, le=1)
    Has_Dal: int = Field(ge=0, le=1)
    Has_Jeem: int = Field(ge=0, le=1)
    Has_Shadda: int = Field(ge=0, le=1)
    Has_Sukun: int = Field(ge=0, le=1)
    Has_Fathatan: int = Field(ge=0, le=1)
    Has_Dammatan: int = Field(ge=0, le=1)
    Has_Kasratan: int = Field(ge=0, le=1)
    Has_Fatha: int = Field(ge=0, le=1)
    Has_Damma: int = Field(ge=0, le=1)
    Has_Kasra: int = Field(ge=0, le=1)
    Has_Quranic_Meem_Mark: int = Field(ge=0, le=1)


class TajweedTextInput(BaseModel):

    arabic_text: str = Field(min_length=1)
    target_text: str = Field(min_length=1)


# ============================================================
# 7. K-MEANS INPUT MODEL
# ============================================================

class LearnerInput(BaseModel):

    Ikhfa_Accuracy: float = Field(ge=0, le=100)
    Iqlab_Accuracy: float = Field(ge=0, le=100)

    Idghaam_No_Ghunnah_Accuracy: float = Field(
        ge=0, le=100
    )

    Idghaam_Ghunnah_Accuracy: float = Field(
        ge=0, le=100
    )

    Ikhfa_Shafawi_Accuracy: float = Field(
        ge=0, le=100
    )

    Idghaam_Shafawi_Accuracy: float = Field(
        ge=0, le=100
    )

    Ghunnah_Accuracy: float = Field(ge=0, le=100)
    Qalqalah_Accuracy: float = Field(ge=0, le=100)


# ============================================================
# 8. DECISION TREE FEATURE EXTRACTION
# ============================================================

def is_arabic_letter(char):

    code = ord(char)

    return (
        (0x0621 <= code <= 0x064A)
        or (0x066E <= code <= 0x06D3)
        or (0x06FA <= code <= 0x06FC)
    )


def nearest_arabic_letter(text, reverse=False):

    characters = reversed(text) if reverse else text

    for char in characters:

        if is_arabic_letter(char):
            return char

    return "NONE"


def extract_tajweed_features(
    arabic_text: str,
    target_text: str
):

    arabic_text = arabic_text.strip()
    target_text = target_text.strip()

    if not arabic_text or not target_text:
        raise ValueError(
            "Both Arabic text fields are required."
        )

    first_position = arabic_text.find(target_text)

    if first_position == -1:
        raise ValueError(
            "The target segment was not found in the Arabic passage. "
            "Please enter the exact segment, including its diacritics."
        )

    second_position = arabic_text.find(
        target_text,
        first_position + 1
    )

    if second_position != -1:
        raise ValueError(
            "The target segment appears more than once. "
            "Please provide a longer, unique target segment."
        )

    start = first_position
    end = start + len(target_text)

    annotated = arabic_text[start:end]

    letters = [
        char for char in annotated
        if is_arabic_letter(char)
    ]

    marks = [
        char for char in annotated
        if unicodedata.category(char).startswith("M")
    ]

    previous_letter = nearest_arabic_letter(
        arabic_text[:start],
        reverse=True
    )

    next_letter = nearest_arabic_letter(
        arabic_text[end:]
    )

    features = {

        "Annotated_Letters": "".join(letters),

        "Previous_Letter": previous_letter,

        "Next_Letter": next_letter,

        "Letter_Count": len(letters),

        "Mark_Count": len(marks),

        "Space_Count": annotated.count(" "),

        "Has_Noon": int("ن" in annotated),

        "Has_Meem": int("م" in annotated),

        "Has_Beh": int("ب" in annotated),

        "Has_Lam": int("ل" in annotated),

        "Has_Ra": int("ر" in annotated),

        "Has_Qaf": int("ق" in annotated),

        "Has_Ta": int("ط" in annotated),

        "Has_Dal": int("د" in annotated),

        "Has_Jeem": int("ج" in annotated),

        "Has_Shadda": int("\u0651" in annotated),

        "Has_Sukun": int("\u0652" in annotated),

        "Has_Fathatan": int("\u064b" in annotated),

        "Has_Dammatan": int("\u064c" in annotated),

        "Has_Kasratan": int("\u064d" in annotated),

        "Has_Fatha": int("\u064e" in annotated),

        "Has_Damma": int("\u064f" in annotated),

        "Has_Kasra": int("\u0650" in annotated),

        "Has_Quranic_Meem_Mark": int("\u06e2" in annotated)
    }

    return features


# ============================================================
# 8A. TAJWEED RULE VALIDATION
# ============================================================

IKHFA_LETTERS = set("تثجذدزسشصضطظفقك")

IDGHAM_GHUNNAH_LETTERS = set("ينمو")

IDGHAM_NO_GHUNNAH_LETTERS = set("لر")

QALQALAH_LETTERS = set("قطبجد")

TANWEEN_MARKS = {
    "\u064b",
    "\u064c",
    "\u064d"
}

NOON_VOWEL_MARKS = {
    "\u064b",
    "\u064c",
    "\u064d",
    "\u064e",
    "\u064f",
    "\u0650"
}

SUKUN_MARK = "\u0652"

SHADDA_MARK = "\u0651"


def get_arabic_letter_records(text):

    records = []

    for index, char in enumerate(text):

        if not is_arabic_letter(char):
            continue

        marks = ""

        next_index = index + 1

        while (
            next_index < len(text)
            and unicodedata.category(
                text[next_index]
            ).startswith("M")
        ):

            marks += text[next_index]
            next_index += 1

        records.append({
            "letter": char,
            "marks": marks,
            "position": index
        })

    return records


def find_applicable_tajweed_rules(
    arabic_text: str,
    target_start: int,
    target_end: int
):

    records = get_arabic_letter_records(arabic_text)

    applicable_rules = set()

    for index, record in enumerate(records):

        letter = record["letter"]
        marks = record["marks"]
        position = record["position"]

        # Only inspect letters inside the selected target.
        if not (
            target_start <= position < target_end
        ):
            continue

        # Find the next Arabic letter in the passage.
        next_letter = None

        if index + 1 < len(records):
            next_letter = records[index + 1]["letter"]

        # ----------------------------------------------------
        # RULE 1: GHUNNAH
        # Noon or Meem with Shaddah
        # ----------------------------------------------------

        if (
            letter in {"ن", "م"}
            and SHADDA_MARK in marks
        ):

            applicable_rules.add("ghunnah")

        # ----------------------------------------------------
        # RULE 2: QALQALAH
        # Qalqalah letter with Sukoon
        # ----------------------------------------------------

        if (
            letter in QALQALAH_LETTERS
            and SUKUN_MARK in marks
        ):

            applicable_rules.add("qalqalah")

        # ----------------------------------------------------
        # RULES 3-6: NOON SAKINAH AND TANWEEN
        # ----------------------------------------------------

        is_noon_sakinah = (
            letter == "ن"
            and (
                SUKUN_MARK in marks
                or not any(
                    mark in marks
                    for mark in NOON_VOWEL_MARKS
                )
            )
        )

        has_tanween = any(
            mark in marks
            for mark in TANWEEN_MARKS
        )

        if is_noon_sakinah or has_tanween:

            if next_letter is not None:

                if next_letter == "ب":

                    applicable_rules.add("iqlab")

                elif next_letter in IDGHAM_GHUNNAH_LETTERS:

                    applicable_rules.add(
                        "idghaam_ghunnah"
                    )

                elif next_letter in IDGHAM_NO_GHUNNAH_LETTERS:

                    applicable_rules.add(
                        "idghaam_no_ghunnah"
                    )

                elif next_letter in IKHFA_LETTERS:

                    applicable_rules.add("ikhfa")

        # ----------------------------------------------------
        # RULES 7-8: MEEM SAKINAH
        # ----------------------------------------------------

        is_meem_sakinah = (
            letter == "م"
            and SUKUN_MARK in marks
        )

        if (
            is_meem_sakinah
            and next_letter is not None
        ):

            if next_letter == "ب":

                applicable_rules.add(
                    "ikhfa_shafawi"
                )

            elif next_letter == "م":

                applicable_rules.add(
                    "idghaam_shafawi"
                )

    return sorted(applicable_rules)


# ============================================================
# 9. ROOT ENDPOINT
# ============================================================

@app.get("/")
def home():

    return {
        "message": "Welcome to Miftah-ul-Qiraat API",
        "status": "Running",
        "version": "1.0.0"
    }


# ============================================================
# 10. HEALTH CHECK ENDPOINT
# ============================================================

@app.get("/health")
def health_check():

    return {
        "status": "healthy",
        "decision_tree_loaded": decision_tree is not None,
        "kmeans_loaded": kmeans_model is not None,
        "scaler_loaded": kmeans_scaler is not None
    }


# ============================================================
# 11. DECISION TREE: RAW ARABIC TEXT ENDPOINT
# ============================================================

@app.post("/predict/tajweed-text")
def predict_tajweed_from_text(data: TajweedTextInput):

    try:

        arabic_text = data.arabic_text.strip()
        target_text = data.target_text.strip()

        # Step 1: Validate input and extract ML features.
        features = extract_tajweed_features(
            arabic_text,
            target_text
        )

        # Step 2: Find target position.
        target_start = arabic_text.find(target_text)

        target_end = (
            target_start + len(target_text)
        )

        # Step 3: Identify applicable Tajweed rules.
        applicable_rules = find_applicable_tajweed_rules(
            arabic_text,
            target_start,
            target_end
        )

        # Step 4: No supported rule applies.
        if not applicable_rules:

            return {
                "success": True,
                "predicted_rule": "no_rule",
                "display_name": "No Tajweed Rule Applies",
                "target_text": target_text,
                "applicable_rules": [],
                "message": (
                    "The selected text does not contain a trigger "
                    "for any of the eight supported Tajweed rules. "
                    "Please select a different Arabic text."
                )
            }

        # Step 5: Prepare Decision Tree input.
        input_df = pd.DataFrame(
            [features],
            columns=DECISION_TREE_FEATURES
        )

        # Step 6: Run the trained Decision Tree.
        model_prediction = str(
            decision_tree.predict(input_df)[0]
        )

        # Step 7: Cross-check the ML prediction.
        if model_prediction in applicable_rules:

            final_prediction = model_prediction

        elif len(applicable_rules) == 1:

            # One rule was identified by the validator.
            # Do not display a contradictory model prediction.
            final_prediction = applicable_rules[0]

        else:

            # Multiple rules apply and the model disagrees.
            return {
                "success": False,
                "predicted_rule": "ambiguous",
                "display_name": "Unable to Identify One Rule",
                "target_text": target_text,
                "applicable_rules": applicable_rules,
                "model_prediction": model_prediction,
                "message": (
                    "Multiple Tajweed rules may apply. "
                    "Please select a more specific Arabic segment."
                )
            }

        # Step 8: Return the validated prediction.
        return {
            "success": True,
            "predicted_rule": final_prediction,
            "display_name": final_prediction.replace(
                "_", " "
            ).title(),
            "target_text": target_text,
            "applicable_rules": applicable_rules,
            "model_prediction": model_prediction,
            "message": (
                "Tajweed rule identified successfully."
            )
        }

    except ValueError as error:

        raise HTTPException(
            status_code=400,
            detail=str(error)
        )

    except Exception as error:

        raise HTTPException(
            status_code=500,
            detail=f"Tajweed prediction failed: {error}"
        )


# ============================================================
# 12. DECISION TREE: EXISTING 24-FEATURE ENDPOINT
# ============================================================

@app.post("/predict/tajweed")
def predict_tajweed(data: TajweedInput):

    try:

        input_data = data.dict()

        input_df = pd.DataFrame(
            [input_data],
            columns=DECISION_TREE_FEATURES
        )

        prediction = decision_tree.predict(input_df)[0]

        return {
            "success": True,
            "predicted_rule": str(prediction),
            "message": "Tajweed rule predicted successfully."
        }

    except Exception as error:

        raise HTTPException(
            status_code=500,
            detail=f"Tajweed prediction failed: {error}"
        )


# ============================================================
# 13. K-MEANS: LEARNER PERFORMANCE CLUSTERING
# ============================================================

@app.post("/predict/learner-level")
def predict_learner_level(data: LearnerInput):

    try:

        input_data = data.dict()

        input_df = pd.DataFrame(
            [input_data],
            columns=KMEANS_FEATURES
        )

        scaled_data = kmeans_scaler.transform(
            input_df
        )

        cluster_prediction = int(
            kmeans_model.predict(scaled_data)[0]
        )

        learner_level = CLUSTER_LABELS.get(
            cluster_prediction,
            "Unknown"
        )

        average_accuracy = round(
            sum(input_data.values())
            / len(KMEANS_FEATURES),
            2
        )

        return {
            "success": True,
            "cluster": cluster_prediction,
            "learner_level": learner_level,
            "average_accuracy": average_accuracy,
            "message": (
                "Learner level predicted successfully."
            )
        }

    except Exception as error:

        raise HTTPException(
            status_code=500,
            detail=f"Learner clustering failed: {error}"
        )
