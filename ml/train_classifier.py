
import json
from pathlib import Path

from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.pipeline import Pipeline
from sklearn.model_selection import cross_val_score


# Training examples: receipt and transaction descriptions.
training_data = {
    "Food": [
        "milk bread cheese eggs supermarket",
        "chicken meat beef pork fish",
        "apples bananas oranges vegetables",
        "restaurant dinner lunch breakfast",
        "pizza burger sandwich pasta",
        "coffee tea juice water",
        "grocery supermarket food market",
        "rice potatoes tomatoes onions",
        "bakery croissant cake chocolate",
        "fresh market dairy products",
        "fruit vegetables organic food",
        "cafe cappuccino espresso pastry",
        "burger king mcdonalds restaurant",
        "kfc chicken meal takeaway",
        "food delivery groceries"
    ],

    "Travel": [
        "taxi ride uber bolt",
        "bus ticket public transport",
        "train railway ticket",
        "flight airline airplane ticket",
        "hotel accommodation booking",
        "petrol gasoline fuel station",
        "parking fee car park",
        "car rental vehicle hire",
        "metro subway transport card",
        "airport transfer shuttle",
        "travel luggage suitcase",
        "gas station diesel fuel",
        "bus fare transport",
        "train station ticket",
        "airbnb hotel reservation"
    ],

    "Bills": [
        "electricity utility bill",
        "water supply monthly bill",
        "internet subscription payment",
        "mobile phone monthly plan",
        "gas heating payment",
        "rent apartment monthly payment",
        "electric power company",
        "telephone service invoice",
        "home insurance payment",
        "wifi broadband subscription",
        "utility company invoice",
        "electricity meter charge",
        "water bill payment",
        "monthly rent housing",
        "internet provider payment"
    ],

    "Shopping": [
        "clothing shoes jacket shirt",
        "electronics headphones laptop phone",
        "computer keyboard mouse monitor",
        "shopping mall purchase",
        "furniture table chair sofa",
        "amazon online shopping order",
        "cosmetics makeup perfume",
        "watch accessories handbag",
        "sports equipment clothing",
        "home appliances washing machine",
        "sneakers trainers footwear",
        "t shirt jeans trousers",
        "phone charger cable",
        "store retail purchase",
        "household goods accessories"
    ],

    "Entertainment": [
        "cinema movie theater ticket",
        "concert music festival ticket",
        "video game purchase",
        "netflix subscription streaming",
        "spotify music subscription",
        "bowling entertainment",
        "museum exhibition ticket",
        "theater performance ticket",
        "amusement park admission",
        "gaming subscription online",
        "movie popcorn cinema",
        "music event festival",
        "nightclub entrance",
        "cinema ticket booking",
        "streaming service subscription"
    ],

    "Health": [
        "pharmacy medicine prescription",
        "doctor medical appointment",
        "hospital medical treatment",
        "dentist dental checkup",
        "vitamins supplements pharmacy",
        "medical examination laboratory",
        "health insurance medical",
        "painkillers medicine tablets",
        "eye clinic glasses prescription",
        "medical supplies bandages",
        "blood test laboratory",
        "clinic consultation doctor",
        "pharmacy skincare medical",
        "dental cleaning treatment",
        "medical equipment"
    ],

    "Other": [
        "bank transfer transaction fee",
        "charity donation payment",
        "government administrative fee",
        "education course tuition",
        "university registration fee",
        "gift purchase donation",
        "pet supplies veterinary",
        "repair maintenance service",
        "miscellaneous expense",
        "personal service payment",
        "document processing fee",
        "subscription service payment",
        "professional consultation",
        "membership registration",
        "other general expense"
    ]
}


# Convert the category dictionary into training samples.
texts = []
labels = []

for category, examples in training_data.items():
    for example in examples:
        texts.append(example)
        labels.append(category)


# Create and train the ML pipeline.
model = Pipeline([
    (
        "tfidf",
        TfidfVectorizer(
            lowercase=True,
            ngram_range=(1, 2),
            sublinear_tf=True
        )
    ),
    (
        "classifier",
        LogisticRegression(
            max_iter=2000,
            class_weight="balanced",
            random_state=42
        )
    )
])

model.fit(texts, labels)


# Evaluate using cross-validation.
scores = cross_val_score(
    model,
    texts,
    labels,
    cv=5
)

print("Model trained successfully!")
print(f"Average cross-validation accuracy: {scores.mean():.2%}")


# Export the trained model parameters.
vectorizer = model.named_steps["tfidf"]
classifier = model.named_steps["classifier"]

model_data = {
    "categories": classifier.classes_.tolist(),
    "vocabulary": vectorizer.vocabulary_,
    "idf": vectorizer.idf_.tolist(),
    "coefficients": classifier.coef_.tolist(),
    "intercepts": classifier.intercept_.tolist(),
    "ngram_range": [1, 2]
}

output_path = Path(__file__).parent / "expense_classifier.json"

with open(output_path, "w", encoding="utf-8") as file:
    json.dump(model_data, file)

print(f"Model exported to: {output_path}")


# Try some example predictions.
test_receipts = [
    "Milk bread cheese apples supermarket",
    "Taxi ride airport transfer",
    "Electricity internet monthly payment",
    "Headphones laptop computer store",
    "Pharmacy medicine prescription"
]

print("\nExample predictions:")

for receipt in test_receipts:
    prediction = model.predict([receipt])[0]
    probabilities = model.predict_proba([receipt])[0]
    confidence = max(probabilities)

    print(
        f"{receipt} -> {prediction} "
        f"({confidence:.1%} confidence)"
    )
