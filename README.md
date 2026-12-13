# OfferLens

OfferLens helps students and job seekers spot suspicious warning signs in job postings and internship or job offer letters before accepting an offer or sending money. Upload a PDF or paste the offer text to run a trained ML model, rule-based checks, and domain/link checks, and get a clear report showing what was flagged.

## How It Works

1. The user uploads a PDF or pastes offer text.
2. The frontend sends the request to the  backend with a browser-generated `X-Session-Token` header (separates browser sessions; not user login).
3. Apache PDFBox extracts readable text and link annotations. If the PDF has fewer than 250 readable characters, OCR runs as a fallback (Tesseract in Docker or Windows OCR locally).
4. Emails, URLs (including `www.` links), and currency amounts are extracted automatically.
5. The ML model scores the text using `offerlens_model.json` (returns `INSUFFICIENT_EVIDENCE` if fewer than 2 tokens match).
6. Rules `R001`–`R010` check common warning signs such as fees, deposits, training kits, free email accounts, domain mismatches, WhatsApp/Telegram contacts, shortened links, Google Forms, restrictive bonds, and missing company details (negated fee statements are skipped).
7. Domain and link checks test DNS resolution and HTTPS TLS (with private/local/metadata IP blocking), compare sender and website domains when both exist, and flag suspicious URLs (`UNVERIFIED` for unknown HTTPS links).
8. `RiskScorer` combines four checks into a score (0–100), with a minimum score of 65 for critical upfront-fee or security-deposit findings.
9. The report is returned to the UI and saved in PostgreSQL.

## Machine Learning and Kaggle Dataset

OfferLens uses **Logistic Regression** trained on the [Real / Fake Job Posting Prediction dataset](https://www.kaggle.com/datasets/shivamb/real-or-fake-fake-jobposting-prediction) (`fake_job_postings.csv`) along with `48` manually prepared offer-letter examples.

| Item | Details |
| :--- | :--- |
| Kaggle dataset (raw) | `17,880` rows (`17,014` legitimate, `866` fraudulent) |
| Kaggle dataset (cleaned) | `15,996` rows (`15,274` legitimate, `722` fraudulent) |
| Offer-letter samples | `48` examples (`24` legitimate, `24` fraudulent) |
| Train / test split | Kaggle `80/20` (`12,830` / `3,166`, grouped by description); offers `75/25` (`36` repeated `12x` / `12`) |
| Feature extraction | TF-IDF (unigrams and bigrams, `5,000` features) |
| Model | Logistic Regression |
| Export & inference | Exported to `offerlens_model.json` for Java inference |



## Tech Stack

**Frontend**
- React
- Vite
- Tailwind CSS
- Recharts
- Lucide React

**Backend**
- Java 21 and Spring Boot 3.4
- Spring Data JPA
- Apache PDFBox
- Lombok
- Swagger / OpenAPI

**Database, ML & Tools**
- PostgreSQL
- Python, Pandas, and Scikit-learn (TF-IDF, Logistic Regression)
- JUnit 5
- Docker and Tesseract OCR

## Frontend API URL

```env
VITE_API_URL=http://localhost:8080
```
## Running Locally

### Backend (IntelliJ IDEA)
1. Open `backend/` as a Maven project (Java 21+).
2. Set `DATABASE_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `CORS_ALLOWED_ORIGINS` in  Run Configuration.
3. Run `OfferLensApplication.java` (`http://localhost:8080`, Swagger UI at `http://localhost:8080/swagger-ui.html`).

### Frontend (VS Code)
1. Open `frontend/` in VS Code.
2. Run `npm install` and then `npm run dev`.
3. Open `http://localhost:5173`.
