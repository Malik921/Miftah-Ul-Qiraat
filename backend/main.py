
from pathlib import Path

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


# Cluster labels are based on the team's previously
# analysed cluster profiles.

CLUSTER_LABELS = {
    0: "Advanced",
    1: "Beginner",
    2: "Intermediate"
}


# ============================================================
# 6. DECISION TREE INPUT MODEL
# ============================================================

class TajweedInput(BaseModel):

    # Categorical features

    Annotated_Letters: str
    Previous_Letter: str
    Next_Letter: str

    # Numerical features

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
# 8. ROOT ENDPOINT
# ============================================================

@app.get("/")
def home():

    return {
        "message": "Welcome to Miftah-ul-Qiraat API",
        "status": "Running",
        "version": "1.0.0"
    }


# ============================================================
# 9. HEALTH CHECK ENDPOINT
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
# 10. TAJWEED CLASSIFICATION ENDPOINT
# ============================================================

@app.post("/predict/tajweed")
def predict_tajweed(data: TajweedInput):

    try:

        input_data = data.dict()

        # Preserve the exact 24 feature names and order.

        input_df = pd.DataFrame(
            [input_data],
            columns=DECISION_TREE_FEATURES
        )

        # The saved Pipeline performs its own
        # OneHotEncoder preprocessing.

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
# 11. LEARNER PERFORMANCE CLUSTERING ENDPOINT
# ============================================================

@app.post("/predict/learner-level")
def predict_learner_level(data: LearnerInput):

    try:

        input_data = data.dict()

        # Preserve the exact eight feature names and order.

        input_df = pd.DataFrame(
            [input_data],
            columns=KMEANS_FEATURES
        )

        # Apply the SAME scaler used during training.

        scaled_data = kmeans_scaler.transform(input_df)

        # Predict the learner's cluster.

        cluster_prediction = int(
            kmeans_model.predict(scaled_data)[0]
        )

        learner_level = CLUSTER_LABELS.get(
            cluster_prediction,
            "Unknown"
        )

        # Calculate average rule accuracy.

        average_accuracy = round(
            sum(input_data.values()) / len(KMEANS_FEATURES),
            2
        )

        return {
            "success": True,
            "cluster": cluster_prediction,
            "learner_level": learner_level,
            "average_accuracy": average_accuracy,
            "message": "Learner level predicted successfully."
        }

    except Exception as error:

        raise HTTPException(
            status_code=500,
            detail=f"Learner clustering failed: {error}"
        )
