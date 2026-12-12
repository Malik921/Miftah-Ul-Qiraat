
# Miftah-Ul-Qiraat - K-Means Clustering

## Purpose
This package contains the trained K-Means clustering model
used to group learners according to their Tajweed performance.

## Model Details
- Algorithm: K-Means Clustering
- Number of clusters: 3
- Input features: 8 Tajweed rule accuracy percentages
- Number of learner records used: 100
- Random state: 42

## Files
1. Miftah_Ul_Qiraat_KMeans_Model.pkl
   Trained K-Means model.

2. Miftah_Ul_Qiraat_KMeans_Scaler.pkl
   StandardScaler used to prepare input features.

3. KMeans_Cluster_Assignments.csv
   Learner records with their assigned clusters.

4. KMeans_Cluster_Profiles.csv
   Average Tajweed accuracy for each cluster.

## Cluster Interpretation
- Cluster 0: Strong performance
- Cluster 1: Needs more practice
- Cluster 2: Moderate performance

## Dataset Note
The learner performance dataset is team-created simulated
data used for model development and testing. It does not
represent actual children's learning results.

## Application Integration
The saved scaler and K-Means model will be loaded by
the Python FastAPI backend for learner performance
clustering in the Android application.
