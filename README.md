# cs7is3-assignment-2-group-2

## Setup

Use JDK 21, Maven, `make`, and `curl`. The collection download is about 618 MB.

```sh
make download
make run
```

Compile the project:

```bash
mvn clean compile
```

### 2. Generate the Indexes

Run `App.java` to process the document collection and generate four Lucene indexes:

```text
data/index_standard/
data/index_english/
data/index_stopwords_only/
data/index_porter_stemming/
```

### 3. Validate the Indexes

Run `IndexTest.java`
This checks the document counts, source collections and extracted titles. All four indexes should report:
```text
Total documents: 528159
Document count: PASS
```
