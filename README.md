# DriveWise AI

**Driving theory practice, an AI study assistant and lesson tracking for driving schools.**

**Live demo:** https://drive-wise-ai-brown.vercel.app (press *Try the student demo*, no sign-up needed)

### In plain words
Getting a driving licence means taking driving lessons and passing a written theory test on road signs, traffic rules and safety. DriveWise AI is a website that a driving school runs for its students:

- **Learners** join a course, read the school's handbook, ask an **AI study assistant** questions (it answers only from the handbook and shows the page), take **timed practice tests**, see their **weakest topic**, and follow their **driving lessons** with the instructor's score and comments.
- **Instructors** upload study PDFs, write test questions, build practice tests, schedule lessons and see class results.
- **Managers (administrators)** manage accounts, courses and enrolments, and see school-wide statistics.

It was designed for driving schools in Nepal (licence categories A, B and K, prices in rupees), but works with any country's material. The demo data is made up.

### Technically
DriveWise AI runs the day-to-day work of a driving school (students, courses, instructors and practical lessons). The **AI study assistant** answers theory questions *only* from the school's own study material and shows the page each answer came from. Students practise with **timed practice (mock) tests** and see a **topic-by-topic report** of what to revise.

The whole backend is **Java (Spring Boot)**. It uses **MySQL / MariaDB** (XAMPP) locally and **PostgreSQL (Neon)** in the hosted demo. The AI parts are **free**:
- The embedding model runs inside the app, offline.
- The optional language model can be any free OpenAI-compatible API (Groq, Google Gemini or a local Ollama).

![Student dashboard](docs/screenshots/student-home.png)

---

## Contents

1. [Features](#1-features)
2. [Technology stack](#2-technology-stack)
3. [How to run it](#3-how-to-run-it)
4. [Demo accounts](#4-demo-accounts)
5. [Turning on a free AI model (optional)](#5-turning-on-a-free-ai-model-optional)
6. [How the AI study assistant works (RAG)](#6-how-the-ai-study-assistant-works-rag)
7. [Evaluating the assistant](#7-evaluating-the-assistant)
8. [Architecture](#8-architecture)
9. [Database design](#9-database-design)
10. [Security](#10-security)
11. [Configuration reference](#11-configuration-reference)
12. [Tests](#12-tests)
13. [Project structure](#13-project-structure)
14. [Limitations and future work](#14-limitations-and-future-work)

---

## 1. Features

The system has three roles. Each user sees only the pages for their role.

### Student
| Feature | What it does |
|---|---|
| **Sign up and enrol** | Create an account, browse courses (licence categories A, B and K) and enrol. |
| **Study material** | Read the PDFs uploaded by the instructors. |
| **AI study assistant** | Ask questions in plain English. Answers come only from the study material and cite the document and page (click a source to open the PDF at that page). If the answer is not in the material, it says *"Not found in the available study material."* instead of guessing. |
| **Mock tests** | Timed multiple-choice tests with a countdown. The test submits automatically when time runs out, and results are marked instantly with an explanation for every question. |
| **Progress report** | Percentage correct for each topic (road signs, traffic rules, safe driving, vehicle mechanics, first aid, environment). The weakest topic is highlighted with links to revise it. |
| **Practical lessons** | Upcoming behind-the-wheel lessons, plus past lessons with the instructor's score (0–10) and remarks. |

### Instructor
| Feature | What it does |
|---|---|
| **Upload study material** | Upload a PDF. It is read, split into passages and indexed for the AI assistant automatically. |
| **Question bank** | Add, edit and hide multiple-choice questions, each tagged with a topic and an explanation. |
| **Mock test builder** | Pick questions by topic, or **pick a random mix** spread evenly across topics. Set the time limit and pass mark, then publish. Questions are locked once students have taken the test, so results stay comparable. |
| **Results** | Every attempt, class performance by topic (the class's weak spots), per-test averages and pass rates, and a **CSV export**. |
| **Practical lessons** | Schedule lessons for your students. The system **blocks double-booking** for both the instructor and the student. Record attendance (present/absent), a score and remarks. |

### Administrator
| Feature | What it does |
|---|---|
| **Dashboard** | Key numbers (students, enrolments, lessons, pass rate, AI usage and response time) and charts of *correct answers by topic* and *enrolments by course*, each with a "show as table" view. |
| **Users** | Create instructor, admin or student accounts, and enable or disable accounts. |
| **Courses** | Create and edit courses (licence category, duration, number of practical lessons, fee) and assign instructors. |
| **Enrolments** | Enrol students, assign an instructor (only one who teaches that course), and mark enrolments completed or cancelled. |
| **AI evaluation** | Run a built-in test set against the assistant and see retrieval accuracy, refusal rate and response time (see [section 7](#7-evaluating-the-assistant)). |

---

## 2. Technology stack

| Layer | Technology | Why |
|---|---|---|
| Language | **Java 25** | Required: the whole backend is in Java |
| Framework | **Spring Boot 4.2** (Spring MVC) | Standard, production-grade Java web framework |
| Views | **Thymeleaf** + **Bootstrap 5.3** + Bootstrap Icons | Server-rendered pages, responsive design |
| Charts | **Chart.js 4** | Admin dashboard charts |
| Database | **MySQL / MariaDB** (XAMPP) | Same setup as a typical college lab |
| Data access | **Spring Data JPA / Hibernate** | Entities and repositories |
| Migrations | **Flyway** | The schema is created automatically from `V1__initial_schema.sql` |
| Security | **Spring Security** (form login, **BCrypt** passwords, CSRF protection, role-based access) | |
| PDF reading | **Apache PDFBox 3** | Extracts text page by page so page numbers are kept |
| Embeddings | **all-MiniLM-L6-v2** (Sentence-BERT, quantized), run on **ONNX Runtime** in the JVM | Free, offline, no API key |
| Tokeniser | Own **pure-Java WordPiece tokenizer** (`WordPieceTokenizer.java`) | No native DLLs (Windows Smart App Control blocks unsigned ones) |
| Vector search | Embeddings stored in MySQL (BLOB) + in-memory **cosine-similarity** search written in Java | No separate vector database needed |
| Language model (optional) | Any **OpenAI-compatible chat API**: Groq, Google Gemini, Ollama… | Free tiers available; the app also works without one |
| Tests | **JUnit 5**, **AssertJ**, **Mockito** | 35 unit tests |
| Build | **Maven** (wrapper included; Maven need not be installed) | |

---

## 3. How to run it

### What you need
- **Java 25** (JDK). Check with `java -version`.
- **XAMPP** (for MySQL/MariaDB).
- Internet only for the first build (Maven downloads the libraries). After that the app works **offline**.

### Steps
1. **Start MySQL.** Open the XAMPP Control Panel and click **Start** next to **MySQL**. The app uses the default XAMPP account (`root` with no password) and creates the database `drivewise_ai` by itself.
2. **Open a terminal in the `DriveWiseAI` folder** and run:

   ```bash
   # Windows (Command Prompt / PowerShell)
   mvnw.cmd spring-boot:run

   # Git Bash / macOS / Linux
   ./mvnw spring-boot:run
   ```
   The first run takes a few minutes while Maven downloads the libraries, including the ~23 MB embedding model.
3. Open **http://localhost:8080** and sign in with a [demo account](#4-demo-accounts). The login page has one-click demo buttons.

On the first start the app:
- creates all tables (Flyway),
- fills in demo data (users, courses, 32 questions, 3 mock tests, lessons and results),
- generates and indexes an 11-page sample **Driving Theory Handbook** PDF, so the AI assistant works straight away.

You'll see `Demo data ready...` in the console.

### Building a runnable jar (optional)
```bash
mvnw.cmd clean package
java -jar target/drivewise-ai-1.0.0.jar
```

### Starting again from a clean database
Stop the app. In phpMyAdmin (http://localhost/phpmyadmin), drop the database `drivewise_ai` (uploaded PDFs are stored in it). Start the app again and the demo data will be recreated.

### Common problems
| Problem | Fix |
|---|---|
| `Communications link failure` | MySQL is not running. Start it in XAMPP. |
| `Port 8080 already in use` | Another app is using the port. Stop it, or set the environment variable `SERVER_PORT=8081`. |
| `Access denied for user 'root'` | Your MySQL root user has a password. Set `DB_PASSWORD` (see [section 11](#11-configuration-reference)). |
| Uploading a PDF says *"The database could not store this PDF"* | XAMPP limits MariaDB packets to 1 MB. In `C:\xampp\mysql\bin\my.ini`, under `[mysqld]`, set `max_allowed_packet=32M` and restart MySQL. |
| Assistant shows *"Passage mode"* | Normal: no AI model key is set. See [section 5](#5-turning-on-a-free-ai-model-optional). |

### Live deployment (Vercel + Neon Postgres)
The hosted copy runs as a container on Vercel (`Dockerfile.vercel`) with a free **Neon Postgres** database from the Vercel Marketplace. Local development still uses MySQL/MariaDB.

- `SPRING_PROFILES_ACTIVE=postgres` turns on `application-postgres.properties`, which reads the `PGHOST_UNPOOLED`, `PGDATABASE`, `PGUSER` and `PGPASSWORD` variables Neon adds to the Vercel project.
- PostgreSQL gets its own copy of the schema in `db/migration-postgresql` (same tables, Postgres types). Change both schema folders together.
- Uploaded PDFs are stored **in the database** (`study_document_files`), so they survive container restarts. PDFs saved on disk by older versions are copied into the database on startup, and the generated demo handbook is recreated if its file was lost.

---

## 4. Demo accounts

| Role | Username | Password | Name |
|---|---|---|---|
| Administrator | `Admin` | `Admin123` | System Administrator |
| Instructor | `Instructor` | `Instructor123` | Ramesh Shrestha |
| Instructor | `sita` | `Instructor123` | Sita Gurung |
| Student | `Student` | `Student123` | Aarav Sharma |
| Student | `anisha`, `bikash`, `sujata`, `nabin`, `pooja`, `rohan` | `Student123` | other demo students |

You can sign in with the username or the email address.

---

## 5. Turning on a free AI model (optional)

The assistant **always works**, even with no language model.

- **Passage mode (default, no key):** the assistant finds the most relevant passage and shows it with its source. It's fast, free and completely offline.
- **AI answer mode (with a key):** a language model reads the top passages and writes a short answer in plain language, citing them as [1], [2]. It is told to answer *only* from those passages and to reply `NOT_FOUND` otherwise.

Any **OpenAI-compatible** chat API works. Set three environment variables before starting the app:

| Provider | Free? | `LLM_BASE_URL` | `LLM_MODEL` (example) | `LLM_API_KEY` |
|---|---|---|---|---|
| **Groq** (default) | Free tier | `https://api.groq.com/openai/v1` | `llama-3.1-8b-instant` | from console.groq.com |
| **Google Gemini** | Free tier | `https://generativelanguage.googleapis.com/v1beta/openai` | `gemini-2.0-flash` | from aistudio.google.com |
| **Ollama** (runs on your PC) | Free, offline | `http://localhost:11434/v1` | `llama3.2` | *(not needed)* |

Example (Windows PowerShell, Groq):
```powershell
$env:LLM_API_KEY = "your-key-here"
.\mvnw.cmd spring-boot:run
```
Example (Command Prompt):
```bat
set LLM_API_KEY=your-key-here
mvnw.cmd spring-boot:run
```
The assistant page then shows *"Model: llama-3.1-8b-instant via Groq"*. If the model cannot be reached (no internet, rate limit), the assistant automatically falls back to passage mode and says so.

> Never commit your API key to Git. Keep it in an environment variable.

---

## 6. How the AI study assistant works (RAG)

The assistant uses **Retrieval-Augmented Generation (RAG)**: it first *retrieves* the relevant pages of the study material, then (optionally) a language model *generates* an answer from them. Because the answer must come from retrieved text, the assistant doesn't make things up, and every answer can be checked against its cited page.

![AI assistant](docs/screenshots/assistant.png)

### 6.1 Indexing a document (when a PDF is uploaded)
Code: `rag/DocumentService.java`

1. **Validate.** The file must end in `.pdf` and start with the `%PDF-` signature. It is stored under a random UUID name, never the user's file name.
2. **Extract text page by page** with PDFBox (`PdfTextExtractor`). Lines that repeat on at least half of the pages, such as running headers, the book title or "page 7", are removed so they don't dilute every passage.
3. **Chunk** (`TextChunker`). Each page is split into passages of about **110 words**, cut at sentence ends. Each passage repeats the last ~**25 words** of the previous one (overlap) so an answer sitting on a boundary isn't lost. A chunk **never spans two pages**, so its page number is always exact.
4. **Embed.** Each passage becomes a **384-number vector** that represents its meaning (`LocalMiniLmEmbedder`):
   - the text is tokenised by our Java **WordPiece** tokenizer,
   - it goes through the **all-MiniLM-L6-v2** Sentence-BERT model on ONNX Runtime,
   - the token vectors are **mean-pooled**,
   - the result is **normalised to length 1**.
5. **Store.** Passages and vectors are saved in MySQL (`document_chunks.embedding` as a BLOB). They are also loaded into an **in-memory index** for fast search. On startup the index is rebuilt from the database.

If something goes wrong, the document is marked **Failed** with a clear reason and nothing is half-saved. Possible reasons: a password-protected PDF, a scanned PDF with no text, or a model error.

### 6.2 Answering a question
Code: `rag/SemanticRetriever.java`, `rag/AssistantService.java`

1. **Embed the question** with the same model.
2. **Score every passage** with **cosine similarity**. Because all vectors have length 1, this is just the dot product:

   `similarity(q, c) = (q · c) / (‖q‖ ‖c‖) = q · c`
3. **Keep the top k = 3** passages, highest first.
4. **Apply the relevance threshold T = 0.25.** Passages below T are thrown away. If **none** are left, the answer is *"Not found in the available study material."* This is what stops the assistant answering questions about cricket or cooking from a driving handbook.
5. **Answer.**
   - *With a language model:* the kept passages are numbered and sent with a strict system prompt (answer only from these passages, cite them like [1], reply `NOT_FOUND` if they don't contain the answer).
   - *Without one:* the best passage is shown as the answer.
6. **Return sources.** Each source shows the document title, page number, similarity score and a snippet, and links to `/documents/{id}/file#page=N`.
7. **Log** the question, answer, mode, top score, sources and response time (`assistant_queries`) for the admin dashboard.

### 6.3 Why these choices
- **The embedding model runs locally.** It is free, needs no internet and no API key, keeps student questions on the centre's computer, and is fast (~10–40 ms per question on a laptop).
- **A Java tokenizer instead of the library's native one.** The usual tokenizer is a Rust DLL that Windows **Smart App Control** blocks. Our WordPiece implementation reads the same `tokenizer.json` vocabulary, so the vectors are the same, and the app runs on locked-down lab PCs.
- **Vectors in MySQL plus an in-memory search.** A driving centre has at most a few thousand passages, so checking them all takes well under a millisecond. There's no separate vector database to install.
- **Texts are embedded one at a time.** The quantized model scales its int8 maths over the whole input, so batching (and padding) would make a passage's vector depend on its neighbours. One at a time keeps vectors reproducible.

---

## 7. Evaluating the assistant

**Admin → Evaluation** runs a test set of questions through the retriever:
- **in-scope** questions, each with the document and page where the answer is,
- **out-of-scope** questions that should be refused.

You can add your own test questions on that page.

| Metric | Meaning |
|---|---|
| **Top-3 page accuracy** | The expected page is among the 3 retrieved passages |
| **Top-1 page accuracy** | The best passage is from the expected page |
| **Document accuracy** | The right document was retrieved |
| **Answered (in scope)** | In-scope questions that passed the threshold (were answered) |
| **Out-of-scope refusal** | Out-of-scope questions correctly answered "not found" |
| **Average retrieval time** | Embedding the question + searching the index |

![Evaluation](docs/screenshots/evaluation.png)

### Results on the demo handbook (18 in-scope + 4 out-of-scope questions)

| Metric | Result |
|---|---|
| Top-3 page accuracy | **100 %** |
| Top-1 page accuracy | **94.4 %** |
| Document accuracy | **100 %** |
| Answered (in scope) | **100 %** |
| Out-of-scope refusal | **100 %** |
| Average retrieval time | **≈ 10–15 ms** |

**How the threshold was chosen.** The evaluation page reports:
- the *lowest* similarity of a correct in-scope match: **0.276**,
- the *highest* similarity of an out-of-scope question: **0.140**.

A good threshold sits between these. With the first guess of **T = 0.40**, three valid questions (oil check, bluebook, overtaking) were wrongly refused. **T = 0.25** answers every in-scope question and still refuses every out-of-scope one. Change it with the `RAG_THRESHOLD` environment variable and re-run the evaluation when you add your own material.

---

## 8. Architecture

```
Browser (Thymeleaf pages, Bootstrap, Chart.js, fetch() for the chat)
   │  HTTP (form login, CSRF-protected)
   ▼
Spring Security  ──  role checks: ADMIN / INSTRUCTOR / STUDENT
   │
Controllers (web/)  ── AuthController, HomeController, CourseController, DocumentController,
   │                    AssistantController (+ JSON API), StudentController, ManageController, AdminController
   ▼
Services (service/, rag/)  ── business rules, transactions
   │     ├─ UserService, CourseService, EnrollmentService, PracticalSessionService
   │     ├─ QuestionService, MockTestService, AttemptService, ReportService, DashboardService
   │     └─ RAG: DocumentService → PdfTextExtractor → TextChunker → LocalMiniLmEmbedder (ONNX)
   │              AssistantService → SemanticRetriever → VectorIndex (cosine) → LlmClient (optional)
   ▼
Repositories (Spring Data JPA)  ──►  MySQL / MariaDB (Flyway-managed schema)
                                     (study PDFs are stored in the database too)
```

**Design points**
- **Controllers stay thin.** Rules live in services and entities. Examples: a test attempt grades itself (`TestAttempt.finish`), and lessons can't clash (`PracticalSessionService.schedule`).
- **Business errors** (`BusinessException`) show as a friendly message on the page. Not-found and forbidden requests show proper 404/403 pages.
- **Time comes from an injected `Clock`**, so time-based rules are testable (test deadlines, "only record a lesson after it started").
- **The in-memory index changes only after the database commit succeeds** (`AfterCommit`). If saving fails, the uploaded file is deleted again.
- **Mock-test timing is enforced on the server.** The deadline is stored when the test starts. Answers that arrive later than the deadline plus a 60-second grace are ignored, so changing the browser's clock doesn't help. Expired attempts are marked automatically.

---

## 9. Database design

The schema is in `src/main/resources/db/migration/` (`V1__initial_schema.sql` plus `V2__study_document_files.sql`, 15 tables).

| Table | Purpose |
|---|---|
| `users` | All accounts; `role` is ADMIN, INSTRUCTOR or STUDENT; BCrypt password hash |
| `courses`, `course_instructors` | Courses (licence category, duration, number of lessons, fee) and which instructors teach them |
| `enrollments` | Student ↔ course, with assigned instructor and status (ACTIVE/COMPLETED/CANCELLED) |
| `practical_sessions` | Scheduled lessons: time, vehicle, place, status, score 0–10, remarks |
| `study_documents` | Uploaded PDFs: title, stored file name, pages, chunks, status (PROCESSING/READY/FAILED) |
| `study_document_files` | The original PDF bytes of each document (one row per document, deleted with it) |
| `document_chunks` | Passages: page number, text and **embedding vector (BLOB)** |
| `assistant_queries` | Log of questions to the assistant: answer, mode, top score, sources, response time |
| `eval_cases` | Evaluation test set: question + expected document and page (empty = out of scope) |
| `questions` | Question bank: 4 options, correct option, explanation, topic |
| `mock_tests`, `mock_test_questions` | Tests and their ordered questions |
| `test_attempts`, `attempt_answers` | Each attempt (deadline, score, %, passed) and each answer given |

Integrity is enforced in the database too: foreign keys, unique constraints (one answer per question per attempt, unique usernames and emails), and `CHECK` constraints (valid roles and statuses, score 0–10, lesson end after start).

---

## 10. Security

- Passwords are hashed with **BCrypt**. Plain passwords are never stored.
- **Role-based access** applies to every URL (`SecurityConfig`) and is re-checked in the services. For example, instructors can only schedule lessons for their own students, and students can only open their own test attempts.
- **CSRF protection** covers all forms and the chat API (the token is sent in a header).
- **Uploads:**
  - PDF only, checked by file signature,
  - 25 MB limit,
  - stored in the database, never under the user's file name,
  - served through a path check that prevents path traversal.
- **CSV export** neutralises spreadsheet formulas (CSV injection).
- **Thymeleaf escapes all output.** Chat answers are added to the page with `textContent`, not raw HTML.
- The language model only sees the passages and the question, never personal data.

---

## 11. Configuration reference

Set these as environment variables, or pass them as `--name=value` on the command line.

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/drivewise_ai?createDatabaseIfNotExist=true&...` | Database connection |
| `DB_USERNAME` | `root` | Database user |
| `DB_PASSWORD` | *(empty)* | Database password |
| `STORAGE_DIR` | `./data/uploads` | Where older versions stored PDFs (read once and copied into the database) |
| `RAG_THRESHOLD` | `0.25` | Relevance threshold T |
| `LLM_BASE_URL` | `https://api.groq.com/openai/v1` | OpenAI-compatible API address |
| `LLM_API_KEY` | *(empty: passage mode)* | API key for the language model |
| `LLM_MODEL` | `llama-3.1-8b-instant` | Model name |
| `SEED_DEMO_DATA` | `true` | Create demo data when the database is empty |

Other settings are in `src/main/resources/application.properties`:
- `app.rag.chunk-words` (110)
- `app.rag.overlap-words` (25)
- `app.rag.top-k` (3)
- `app.llm.timeout` (60 s)

---

## 12. Tests

```bash
mvnw.cmd test
```
**35 unit tests** (JUnit 5, AssertJ, Mockito):

| Test class | What it checks |
|---|---|
| `TextChunkerTest` | Chunk size limit, sentence boundaries, overlap, nothing lost, page numbers kept, long-sentence splitting |
| `PdfTextExtractorTest` | Running headers and page numbers removed; short documents untouched |
| `RetrievalTest` | Cosine similarity, vector ↔ bytes, top-k ordering, adding and removing documents, **threshold → "not found"** |
| `LocalEmbedderTest` | WordPiece tokenisation, [CLS]/[SEP] and truncation, 384-d unit vectors, **similar meaning scores higher than unrelated text** (real model) |
| `AssistantServiceTest` | Not-found path, passage mode, grounded LLM answer, LLM refusal, **fallback when the model is down**, prompt format, input validation |
| `TestScoringTest` | Score, percentage, pass mark (inclusive), unanswered = wrong, topic breakdown |
| `ReportServiceTest` | CSV quoting and formula neutralisation |

---

## 13. Project structure

```
DriveWiseAI/
├── pom.xml                          Maven build (dependencies)
├── mvnw, mvnw.cmd, .mvn/            Maven wrapper
├── README.md
├── docs/
│   ├── Proposal_DriveWiseAI_Java.docx   Project proposal (updated for the Java stack)
│   └── screenshots/
└── src/
    ├── main/java/com/drivewise/
    │   ├── DriveWiseApplication.java    Entry point
    │   ├── config/        Security, Clock bean, demo data seeder, sample handbook PDF generator
    │   ├── domain/        JPA entities and enums (User, Course, Enrollment, PracticalSession,
    │   │                  StudyDocument, DocumentChunk, Question, MockTest, TestAttempt, ...)
    │   ├── repository/    Spring Data JPA repositories (with reporting queries)
    │   ├── service/       Business logic (users, courses, enrolments, lessons, tests, reports, dashboard)
    │   ├── rag/           AI assistant: PDF extraction, chunking, tokenizer, embeddings,
    │   │                  vector index, retriever, LLM client, evaluation
    │   ├── dto/           Form objects and view records
    │   ├── security/      Login (username or email) and the signed-in user
    │   ├── exception/     Error types and global error handling
    │   ├── util/          After-commit helper, formatting
    │   └── web/           Controllers
    ├── main/resources/
    │   ├── application.properties
    │   ├── db/migration/V1__initial_schema.sql
    │   ├── templates/     Thymeleaf pages (auth, dashboard, courses, documents, assistant,
    │   │                  tests, student, manage, admin, error, fragments)
    │   └── static/        app.css, favicon
    └── test/java/com/drivewise/   Unit tests
```

---

## 14. Limitations and future work

- **Scanned PDFs** (photos of pages) have no text layer. They are rejected with a message. OCR (for example Tesseract) could be added.
- **English only.** all-MiniLM-L6-v2 is an English model. A multilingual model such as `paraphrase-multilingual-MiniLM-L12-v2` (also ONNX) would allow questions in **Nepali**.
- The in-memory index suits a single centre (thousands of passages). A multi-centre deployment could use MySQL 9 vector search or pgvector.
- There are no email or SMS reminders for lessons yet.
- In passage mode the "answer" is the best passage itself. A language model gives shorter, more natural answers.
- Driving rules in the sample handbook are simplified **demo content**. A real centre should upload the official Department of Transport Management material.

---

### Screenshots

| | |
|---|---|
| ![Login](docs/screenshots/login.png) | ![Admin dashboard](docs/screenshots/admin-home.png) |
| ![Test result](docs/screenshots/result.png) | ![Progress](docs/screenshots/progress.png) |
| ![Test builder](docs/screenshots/test-form.png) | ![Lessons](docs/screenshots/manage-lessons.png) |
