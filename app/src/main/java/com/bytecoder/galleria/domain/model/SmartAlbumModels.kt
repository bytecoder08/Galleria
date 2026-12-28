package com.bytecoder.galleria.domain.model

enum class SmartAlbumCategory(val displayName: String, val subtitle: String) {
    PEOPLE("People", "Portraits and moments with people"),
    SELFIES("Selfies", "Self-portraits and front camera"),
    PETS("Pets", "Dogs, cats, and companion animals"),
    ANIMALS("Animals", "Wildlife and other animals"),
    NATURE("Nature", "Landscapes, plants, and outdoors"),
    FOOD("Food", "Meals, drinks, and dining"),
    VEHICLES("Vehicles", "Cars, bikes, planes, and transport"),
    DOCUMENTS("Documents", "Text, receipts, and paperwork"),
    SCREENSHOTS("Screenshots", "Screen captures"),
    TRAVEL("Travel", "Trips, landmarks, and places"),
    EVENTS("Events", "Celebrations and gatherings"),
    ACTIVITIES("Activities", "Sports, hobbies, and outings"),
    OTHER("Other", "Other recognized scenes");

    companion object {
        fun fromDisplayName(name: String): SmartAlbumCategory? =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) }
    }
}

/**
 * Maps raw on-device ML Kit image labels and media metadata hints into
 * Galleria's Smart Album categories.
 */
object SmartAlbumLabelMapper {
    fun map(
        labels: List<Pair<String, Float>>,
        displayName: String,
        collectionName: String?,
    ): Map<SmartAlbumCategory, Float> {
        val result = linkedMapOf<SmartAlbumCategory, Float>()
        val nameLower = displayName.lowercase()
        val albumLower = collectionName.orEmpty().lowercase()

        if ("screenshot" in nameLower || "screenshot" in albumLower || "screen_shot" in nameLower) {
            result[SmartAlbumCategory.SCREENSHOTS] = 1.0f
        }
        if ("selfie" in nameLower || "selfie" in albumLower) {
            result[SmartAlbumCategory.SELFIES] = 0.95f
        }

        for ((rawLabel, confidence) in labels) {
            if (confidence < 0.50f) continue
            val l = rawLabel.lowercase()
            val category = when {
                l in PEOPLE_LABELS -> SmartAlbumCategory.PEOPLE
                l in SELFIE_LABELS -> SmartAlbumCategory.SELFIES
                l in PET_LABELS -> SmartAlbumCategory.PETS
                l in ANIMAL_LABELS -> SmartAlbumCategory.ANIMALS
                l in NATURE_LABELS -> SmartAlbumCategory.NATURE
                l in FOOD_LABELS -> SmartAlbumCategory.FOOD
                l in VEHICLE_LABELS -> SmartAlbumCategory.VEHICLES
                l in DOCUMENT_LABELS -> SmartAlbumCategory.DOCUMENTS
                l in SCREENSHOT_LABELS -> SmartAlbumCategory.SCREENSHOTS
                l in TRAVEL_LABELS -> SmartAlbumCategory.TRAVEL
                l in EVENT_LABELS -> SmartAlbumCategory.EVENTS
                l in ACTIVITY_LABELS -> SmartAlbumCategory.ACTIVITIES
                else -> null
            } ?: continue
            val prev = result[category] ?: 0f
            if (confidence > prev) result[category] = confidence
        }

        if (result.isEmpty() && labels.isNotEmpty()) {
            val top = labels.maxByOrNull { it.second }
            if (top != null && top.second >= 0.5f) {
                result[SmartAlbumCategory.OTHER] = top.second
            }
        }
        return result
    }

    private val PEOPLE_LABELS = setOf("person", "people", "human", "smile", "crowd", "portrait", "face", "baby", "child", "adult", "man", "woman", "fashion", "hand", "hair", "beard", "eyelash")
    private val SELFIE_LABELS = setOf("selfie", "dude", "cool")
    private val PET_LABELS = setOf("dog", "cat", "puppy", "kitten", "pet", "hamster", "rabbit", "goldfish", "canary")
    private val ANIMAL_LABELS = setOf("animal", "bird", "wildlife", "horse", "fish", "insect", "butterfly", "deer", "bear", "lion", "tiger", "elephant", "mammal", "reptile", "amphibian", "cattle", "sheep")
    private val NATURE_LABELS = setOf("nature", "tree", "plant", "flower", "sky", "cloud", "mountain", "beach", "ocean", "sea", "lake", "river", "forest", "grass", "leaf", "sunset", "sunrise", "garden", "park", "water", "rock", "desert", "snow", "field", "landscape", "outdoor")
    private val FOOD_LABELS = setOf("food", "dish", "meal", "cuisine", "drink", "coffee", "tea", "cake", "dessert", "fruit", "vegetable", "pizza", "burger", "bread", "fast food", "breakfast", "lunch", "dinner", "snack", "chocolate", "beverage", "juice", "wine", "salad", "pasta", "rice", "soup", "sushi")
    private val VEHICLE_LABELS = setOf("car", "vehicle", "bicycle", "motorcycle", "bus", "truck", "train", "airplane", "boat", "ship", "scooter", "van", "wheel", "tire", "automotive", "auto")
    private val DOCUMENT_LABELS = setOf("document", "paper", "text", "receipt", "screenshot", "handwriting", "book", "newspaper", "magazine", "poster", "menu", "business card", "notebook", "page", "whiteboard", "font", "signage", "invoice")
    private val SCREENSHOT_LABELS = setOf("screenshot", "mobile phone", "web page", "software", "computer monitor")
    private val TRAVEL_LABELS = setOf("building", "architecture", "city", "street", "bridge", "tower", "castle", "temple", "church", "monument", "landmark", "hotel", "airport", "suitcase", "luggage", "map", "road", "highway", "horizon", "tourism")
    private val EVENT_LABELS = setOf("wedding", "party", "birthday", "concert", "festival", "ceremony", "fireworks", "balloon", "parade", "graduation", "stage", "crowd", "holiday", "christmas", "candle")
    private val ACTIVITY_LABELS = setOf("sport", "sports", "running", "swimming", "cycling", "hiking", "climbing", "dancing", "singing", "music", "guitar", "piano", "football", "soccer", "basketball", "tennis", "baseball", "yoga", "fitness", "gym", "camping", "cooking", "painting", "gaming", "ball")
}
