import csv
import subprocess
from pathlib import Path

# Configuration
TREC_EVAL = "./trec_eval/trec_eval"
QRELS = "data/qrels.txt"
RESULTS_DIR = Path("data/results")

ANALYSERS = [
    "standard",
    "english",
    "stopwords_only",
    "porter_stemming"
]

MODELS = [
    "bm25",
    "vsm",
    "lmdirichlet",
    "dfr"
]

results = []

# Evaluate every combination
for analyser in ANALYSERS:
    for model in MODELS:

        run_name = f"{analyser}_{model}"
        run_file = RESULTS_DIR / f"{run_name}.trec"

        if not run_file.exists():
            print(f"WARNING: Missing {run_file}")
            continue

        command = [
            TREC_EVAL,
            "-m", "map",
            "-m", "P.10",
            "-m", "ndcg_cut.10",
            QRELS,
            str(run_file)
        ]

        try:
            output = subprocess.check_output(
                command,
                text=True,
                stderr=subprocess.STDOUT
            )

            scores = {}

            for line in output.splitlines():
                parts = line.split()

                if len(parts) == 3:
                    scores[parts[0]] = float(parts[2])

            results.append({
                "Analyser": analyser,
                "Model": model,
                "MAP": scores.get("map"),
                "P@10": scores.get("P_10"),
                "NDCG@10": scores.get("ndcg_cut_10")
            })

            print(f"Evaluated: {run_name}")

        except subprocess.CalledProcessError as error:
            print(f"ERROR evaluating {run_name}:")
            print(error.output)

# Sort by MAP, highest first
results.sort(
    key=lambda row: row["MAP"] if row["MAP"] is not None else -1,
    reverse=True
)

# Add ranking
for rank, row in enumerate(results, 1):
    row["Rank"] = rank

# Save CSV
columns = [
    "Rank",
    "Analyser",
    "Model",
    "MAP",
    "P@10",
    "NDCG@10"
]

with open("data/evaluation_summary.csv", "w", newline="") as file:
    writer = csv.DictWriter(file, fieldnames=columns)
    writer.writeheader()
    writer.writerows(results)

# Save Markdown table
with open("data/evaluation_summary.md", "w") as file:
    file.write("# Information Retrieval Evaluation Results\n\n")
    file.write("| Rank | Analyser | Model | MAP | P@10 | NDCG@10 |\n")
    file.write("|---:|---|---|---:|---:|---:|\n")

    for row in results:
        file.write(
            f"| {row['Rank']} "
            f"| {row['Analyser']} "
            f"| {row['Model']} "
            f"| {row['MAP']:.4f} "
            f"| {row['P@10']:.4f} "
            f"| {row['NDCG@10']:.4f} |\n"
        )

# Display results
print("\n" + "=" * 85)
print("INFORMATION RETRIEVAL EVALUATION")
print("=" * 85)

print(
    f"{'Rank':<6}{'Analyser':<20}{'Model':<17}"
    f"{'MAP':<12}{'P@10':<12}{'NDCG@10':<12}"
)

print("-" * 85)

for row in results:
    print(
        f"{row['Rank']:<6}"
        f"{row['Analyser']:<20}"
        f"{row['Model']:<17}"
        f"{row['MAP']:<12.4f}"
        f"{row['P@10']:<12.4f}"
        f"{row['NDCG@10']:<12.4f}"
    )

print("-" * 85)
print(f"\nSuccessfully evaluated {len(results)}/16 configurations.")

if results:
    print(
        f"Best configuration: {results[0]['Analyser']} + "
        f"{results[0]['Model']}"
    )
    print(f"Best MAP: {results[0]['MAP']:.4f}")

print("\nFiles created:")
print("  data/evaluation_summary.csv")
print("  data/evaluation_summary.md")
