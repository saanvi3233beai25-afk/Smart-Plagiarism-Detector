# Smart Plagiarism Detector (Java + HTML/CSS/JS)

Java 11 ya naya JDK chahiye. Is folder ke andar se chalao.

| Kaam | Windows | Linux / Mac |
|---|---|---|
| Website (http://localhost:8080) | `run.bat` | `./run.sh` |
| Console menu | `run.bat console` | `./run.sh console` |
| Tests | `run.bat test` | `./run.sh test` |

Database ke liye `lib/README.txt` dekho.

## Problem and use cases
Do ya zyada text documents ke beech copied content ka andaza lagana. User: documents compare kare,
matching phrases dekhe, history dekhe, note likhe, delete kare, CSV export/import kare.

## Data flow
Browser (web/) -> WebServer -> DocumentComparator -> TextPreprocessor -> ComparisonPipeline
-> SimilarityCalculator + PhraseMatcher -> HistoryStore (database ya CSV) -> JSON -> Browser

## Syllabus topic kahan hai
| Topic | File |
|---|---|
| wait/notifyAll, producer-consumer | BoundedBuffer, ComparisonPipeline |
| JDBC, DriverManager, Connection | Database, JdbcComparisonStore |
| PreparedStatement, ResultSet, CRUD | JdbcComparisonStore |
| Lambda, method references, Stream API | DocumentComparator, WordFrequency, PhraseMatcher, Statistics |
| Generics, bounded types | Pair, BoundedBuffer, Repository<T extends Identifiable>, ComparisonPipeline |
| StreamTokenizer | TextPreprocessor.loadStopWords |
| FileInputStream / FileOutputStream | ReportWriter, WebServer |
| FileReader / FileWriter, CSV, validation | CsvFiles, DocumentReader |

`ReportWriter` abhi sirf tests mein use hota hai (byte stream writing aur copy ka example).

## Database
Table `comparisons(id, document_a, document_b, similarity, level, common_words, phrases, created_at, note)`

## Viva points
- `wait()` while loop mein kyun? Jaagne ke baad condition dobara check karni padti hai.
- `notifyAll()` kyun? Producer aur consumers ek hi monitor par wait karte hain.
- PreparedStatement kyun? Input SQL ka hissa nahi banta, isliye SQL injection nahi hota.
- Cosine similarity: word-count vectors ke beech ka angle. Ye meaning nahi samajhta, sirf words dekhta hai.
