COLLECTION := data/collection.zip
TOPICS := data/topics.txt

.PHONY: download run

download: $(COLLECTION) $(TOPICS)

$(COLLECTION):
	mkdir -p data
	curl --fail --location --retry 2 \
	  'https://drive.usercontent.google.com/download?id=17KpMCaE34eLvdiTINqj1lmxSBSu8BtDP&export=download&confirm=t' \
	  --output '$@.part'
	mv '$@.part' '$@'

$(TOPICS):
	mkdir -p data
	curl --fail --location --retry 2 \
	  'https://drive.google.com/uc?export=download&id=1CaCtA2RHhW4DP--5HyHnKm9jjqyWvc99' \
	  --output '$@.part'
	mv '$@.part' '$@'

run:
	mvn compile exec:java
