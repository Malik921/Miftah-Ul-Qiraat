# Miftah-Ul-Qiraat

### An AI-Powered Interactive Quran Learning Application

**Miftah-ul-Qiraat** is an AI-powered Android application designed to make Quran learning interactive, accessible, and engaging for young children, particularly those aged **4–8 years**.

The application combines traditional Quranic learning concepts with Artificial Intelligence and Machine Learning to help children learn Arabic letter articulation (Makharij), understand Tajweed rules, explore Quranic Surahs, and practise their knowledge through interactive quizzes.

---

## 🌟 Key Features

### 1. Makharij (Arabic Letter Articulation)

- Interactive flashcards for Arabic letters.
- Learning resources explaining the articulation points of Arabic letters.
- Child-friendly learning experience.

### 2. Tajweed Learning

An interactive module covering eight fundamental Tajweed rules:

1. Ikhfa
2. Iqlab
3. Idghaam with Ghunnah
4. Idghaam without Ghunnah
5. Ikhfa Shafawi
6. Idghaam Shafawi
7. Ghunnah
8. Qalqalah

The module includes:

- Rule explanations and Arabic examples.
- Highlighted Tajweed letters.
- Practice exercises.
- Multiple-choice questions.
- AI-based Tajweed rule identification.

### 3. AI Tajweed Lab

An intelligent feature powered by a trained Machine Learning model.

- Accepts Arabic text examples.
- Predicts the applicable Tajweed rule.
- Uses a trained Decision Tree classifier.
- Communicates with the Python backend through REST APIs.

### 4. Surah Information

- Interactive Surah flashcards.
- Information about Quranic Surahs.
- Makki and Madani classifications.
- Short meanings and central themes.
- Urdu and English Tafsir references based on Tafsir Ibn Kathir.

### 5. Interactive Quizzes

- Rule Identification questions.
- Multiple-choice questions (MCQs).
- Practice activities covering all eight Tajweed rules.
- A total of 480 prepared practice questions.

---

## 🤖 Artificial Intelligence and Machine Learning

Miftah-ul-Qiraat integrates Machine Learning to provide intelligent Tajweed rule identification and learner performance analysis.

**1. Decision Tree Classification**

A Decision Tree classifier was trained to identify eight Tajweed rules from Arabic text using engineered textual and numerical features.

- Model: Decision Tree Classifier
- Selected maximum depth: 12
- Test accuracy: 100%
- Evaluation: Train-test split with Ayah-level separation to prevent data leakage.
- Saved model: `Miftah_Ul_Qiraat_Decision_Tree_Depth12.pkl`

**2. K-Means Clustering**

K-Means clustering is used to group learners according to their performance across Tajweed rules.

- Algorithm: K-Means
- Number of clusters: 3
- Input: Eight Tajweed rule accuracy features.
- Learner dataset: 100 synthetic learner records.
- Purpose: Identify different learner performance patterns.

**3. Data Preprocessing and Feature Engineering**

The Tajweed dataset was filtered to include the eight selected rules and processed to extract relevant textual and numerical features for model training.

---

## 🛠️ Technologies Used

| Component               | Technologies           |
| ----------------------- | ---------------------- |
| Android Frontend        | Kotlin, XML            |
| Development Environment | Android Studio         |
| Backend                 | Python, FastAPI        |
| Machine Learning        | Scikit-learn           |
| Algorithms              | Decision Tree, K-Means |
| Data Processing         | Pandas, NumPy          |
| Model Serialization     | Joblib                 |
| API Communication       | REST API               |
| Version Control         | Git and GitHub         |

---

## 📊 Dataset Information

The Tajweed classification dataset was obtained from the following publicly available GitHub repository:

**Source:** [cpf​air/quran-tajweed](https://github.com/cpfair/quran-tajweed)

The project uses Quranic text and Tajweed annotations to prepare the classification dataset.

**Dataset Statistics:**

- Original combined dataset: 60,057 rows.
- Filtered dataset: 20,939 rows.
- Selected Tajweed categories: 8.
- Missing values after preprocessing: 0.

The practice question bank contains 480 questions, with 30 Rule Identification questions and 30 MCQs for each Tajweed rule.

---

## 🏗️ System Architecture

The application follows a separate frontend and backend architecture.

**Android Application → FastAPI Backend → Trained ML Models → Prediction Response → Android Application**

The Android application provides the user interface, while the Python backend handles Machine Learning predictions and related API requests.

---

## 🎯 Target Audience

Miftah-ul-Qiraat is primarily designed for young children aged **4–8 years** who are beginning their Quran learning journey.

The application aims to provide an accessible and interactive learning environment that supports early Quran education through digital learning resources and AI-powered features.

Parents and Quran instructors can also use the application as a supplementary educational resource.

---

## 👩‍💻 Project Team

**Project Team Members:**

**1. Aysha Shafiq Malik — Team Lead**

- Machine Learning model development and evaluation.
- Dataset preprocessing and feature engineering.
- Backend development and API integration.
- Application development and system integration.
- Project coordination and documentation.

**2. Qandeel Fatima — Team Member**

- Dataset preparation and organization.
- K-Means clustering and learner performance analysis.
- Model evaluation and supporting documentation.
- Assistance and support in frontend development.

---

## 🎓 Academic Information

- **Course:** CS-451 Artificial Intelligence
- **Institution:** International Islamic University Islamabad (IIUI)
- **Project Track:** Track B – Product Development
- **Project Title:** Miftah-ul-Qiraat
- **Project Type:** AI-Powered Android Application

---

## 📌 Future Enhancements

- Voice-based Quran recitation analysis.
- Advanced pronunciation feedback.
- Expanded interactive Quran learning activities.
- Improved learner progress tracking.
- Additional AI-powered learning features.

---

**Miftah-ul-Qiraat — Making Quran Learning Interactive, Intelligent, and Accessible.** 🕌
