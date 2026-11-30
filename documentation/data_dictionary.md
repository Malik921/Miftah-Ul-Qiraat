# Miftah-Ul-Qiraat — Data Dictionary

## 1. Dataset Overview

The Miftah-Ul-Qiraat project uses Quranic Tajweed annotations from the [Quran Tajweed GitHub repository](https://github.com/cpfair/quran-tajweed).

The original combined dataset contains 60,057 annotation records. After filtering for the eight selected Tajweed rules, the prepared dataset contains 20,939 examples.

## 2. Dataset Fields

| Field | Data Type | Description |
|---|---|---|
| Surah | Integer | Number identifying the Quranic Surah |
| Ayah | Integer | Number identifying the Ayah within the Surah |
| Arabic_Ayah | String | Complete Arabic text of the corresponding Ayah |
| Tajweed_Text | String | Exact Arabic text covered by the Tajweed annotation |
| Tajweed_Rule | String | Label identifying the applicable Tajweed rule |
| Start_Position | Integer | Starting character position of the annotation |
| End_Position | Integer | Ending character position of the annotation (exclusive) |

## 3. Classification Labels

The target variable is `Tajweed_Rule`, containing eight classes:

1. ikhfa
2. iqlab
3. idghaam_no_ghunnah
4. idghaam_ghunnah
5. ikhfa_shafawi
6. idghaam_shafawi
7. ghunnah
8. qalqalah

## 4. Rule-wise Distribution

| Tajweed Rule | Number of Examples |
|---|---:|
| Ikhfa | 5,301 |
| Iqlab | 562 |
| Idghaam without Ghunnah | 1,035 |
| Idghaam with Ghunnah | 3,933 |
| Ikhfa Shafawi | 496 |
| Idghaam Shafawi | 832 |
| Ghunnah | 4,946 |
| Qalqalah | 3,834 |
| **Total** | **20,939** |

## 5. Data Usage

The prepared Quranic dataset will be used for supervised Decision Tree classification. Arabic character and contextual features will be developed to predict the applicable Tajweed rule.

Separate numerical learner-practice records will be prepared for K-Means clustering to identify learner-performance patterns and support revision recommendations.
