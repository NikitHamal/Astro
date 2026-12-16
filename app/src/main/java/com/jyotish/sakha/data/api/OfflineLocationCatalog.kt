package com.jyotish.sakha.data.api

import java.util.Locale

/**
 * Pre-populated offline database of all 77 districts and major towns of Nepal,
 * along with major global cities. Enables full offline location search functionality.
 */
object OfflineLocationCatalog {

    data class OfflineLocation(
        val name: String,
        val districtOrState: String,
        val country: String,
        val latitude: Double,
        val longitude: Double,
        val timezoneId: String,
        val aliases: List<String> = emptyList()
    ) {
        val displayName: String
            get() = "$name, $districtOrState, $country"

        fun toGeocodingResult(): GeocodingService.GeocodingResult {
            return GeocodingService.GeocodingResult(
                displayName = displayName,
                latitude = latitude,
                longitude = longitude,
                type = "city",
                importance = 0.95,
                city = name,
                state = districtOrState,
                country = country,
                timezoneId = timezoneId
            )
        }
    }

    val LOCATIONS: List<OfflineLocation> = listOf(
        // ==========================================
        // NEPAL - ALL 77 DISTRICTS & MAJOR TOWNS
        // ==========================================
        // Bagmati Province
        OfflineLocation("Kathmandu", "Bagmati", "Nepal", 27.7172, 85.3240, "Asia/Kathmandu", listOf("KTM", "Kantipur", "Thamel", "Kathmandu District")),
        OfflineLocation("Lalitpur", "Bagmati", "Nepal", 27.6667, 85.3222, "Asia/Kathmandu", listOf("Patan", "Lalitpur District")),
        OfflineLocation("Bhaktapur", "Bagmati", "Nepal", 27.6710, 85.4298, "Asia/Kathmandu", listOf("Bhadgaon", "Bhaktapur District")),
        OfflineLocation("Bharatpur", "Chitwan, Bagmati", "Nepal", 27.6833, 84.4333, "Asia/Kathmandu", listOf("Chitwan", "Narayangarh", "Ratnanagar", "Chitwan District")),
        OfflineLocation("Hetauda", "Makwanpur, Bagmati", "Nepal", 27.4286, 85.0333, "Asia/Kathmandu", listOf("Makwanpur", "Makwanpur District")),
        OfflineLocation("Dhulikhel", "Kavrepalanchok, Bagmati", "Nepal", 27.6253, 85.5561, "Asia/Kathmandu", listOf("Kavre", "Banepa", "Panauti", "Kavre District")),
        OfflineLocation("Chautara", "Sindhupalchok, Bagmati", "Nepal", 27.7761, 85.7144, "Asia/Kathmandu", listOf("Sindhupalchowk", "Melamchi", "Sindhupalchok District")),
        OfflineLocation("Charikot", "Dolakha, Bagmati", "Nepal", 27.6717, 86.0333, "Asia/Kathmandu", listOf("Dolakha", "Jiri", "Dolakha District")),
        OfflineLocation("Manthali", "Ramechhap, Bagmati", "Nepal", 27.3917, 86.0667, "Asia/Kathmandu", listOf("Ramechhap", "Ramechhap District")),
        OfflineLocation("Sindhulimadi", "Sindhuli, Bagmati", "Nepal", 27.2500, 85.9667, "Asia/Kathmandu", listOf("Sindhuli", "Kamalamai", "Sindhuli District")),
        OfflineLocation("Dhading Besi", "Dhading, Bagmati", "Nepal", 27.8667, 84.9000, "Asia/Kathmandu", listOf("Dhading", "Nilkantha", "Dhading District")),
        OfflineLocation("Bidur", "Nuwakot, Bagmati", "Nepal", 27.9100, 85.1600, "Asia/Kathmandu", listOf("Nuwakot", "Trishuli", "Battar", "Nuwakot District")),
        OfflineLocation("Dhunche", "Rasuwa, Bagmati", "Nepal", 28.1136, 85.2975, "Asia/Kathmandu", listOf("Rasuwa", "Syabrubesi", "Rasuwa District")),

        // Gandaki Province
        OfflineLocation("Pokhara", "Kaski, Gandaki", "Nepal", 28.2096, 83.9856, "Asia/Kathmandu", listOf("Kaski", "Lekhnath", "Pokhara Sub-Metropolitan", "Kaski District")),
        OfflineLocation("Damauli", "Tanahun, Gandaki", "Nepal", 27.9667, 84.2833, "Asia/Kathmandu", listOf("Tanahun", "Vyas", "Bandipur", "Tanahun District")),
        OfflineLocation("Putalibazar", "Syangja, Gandaki", "Nepal", 28.0944, 83.8764, "Asia/Kathmandu", listOf("Syangja", "Waling", "Galyang", "Syangja District")),
        OfflineLocation("Gorkha", "Gandaki", "Nepal", 28.0000, 84.6333, "Asia/Kathmandu", listOf("Gorkha Bazar", "Prithvinarayan", "Gorkha District")),
        OfflineLocation("Besisahar", "Lamjung, Gandaki", "Nepal", 28.2333, 84.3833, "Asia/Kathmandu", listOf("Lamjung", "Lamjung District")),
        OfflineLocation("Chame", "Manang, Gandaki", "Nepal", 28.5500, 84.2333, "Asia/Kathmandu", listOf("Manang", "Manang District")),
        OfflineLocation("Jomsom", "Mustang, Gandaki", "Nepal", 28.7833, 83.7333, "Asia/Kathmandu", listOf("Mustang", "Muktinath", "Mustang District")),
        OfflineLocation("Beni", "Myagdi, Gandaki", "Nepal", 28.3444, 83.5656, "Asia/Kathmandu", listOf("Myagdi", "Myagdi District")),
        OfflineLocation("Kusma", "Parbat, Gandaki", "Nepal", 28.2250, 83.6800, "Asia/Kathmandu", listOf("Parbat", "Parbat District")),
        OfflineLocation("Baglung", "Gandaki", "Nepal", 28.2667, 83.6000, "Asia/Kathmandu", listOf("Baglung Bazar", "Baglung District")),
        OfflineLocation("Kawasoti", "Nawalpur, Gandaki", "Nepal", 27.6500, 84.1333, "Asia/Kathmandu", listOf("Nawalparasi East", "Gaidakot", "Devchuli", "Nawalpur District")),

        // Koshi Province
        OfflineLocation("Biratnagar", "Morang, Koshi", "Nepal", 26.4525, 87.2718, "Asia/Kathmandu", listOf("Morang", "Morang District")),
        OfflineLocation("Dharan", "Sunsari, Koshi", "Nepal", 26.8124, 87.2834, "Asia/Kathmandu", listOf("Sunsari", "Sunsari District")),
        OfflineLocation("Itahari", "Sunsari, Koshi", "Nepal", 26.6639, 87.2783, "Asia/Kathmandu", listOf("Itahari Sub-Metropolitan")),
        OfflineLocation("Inaruwa", "Sunsari, Koshi", "Nepal", 26.6000, 87.1500, "Asia/Kathmandu", listOf("Sunsari HQ")),
        OfflineLocation("Bhadrapur", "Jhapa, Koshi", "Nepal", 26.5443, 88.0934, "Asia/Kathmandu", listOf("Jhapa", "Jhapa District")),
        OfflineLocation("Birtamod", "Jhapa, Koshi", "Nepal", 26.6385, 87.9892, "Asia/Kathmandu", listOf("Birtamode", "Jhapa")),
        OfflineLocation("Damak", "Jhapa, Koshi", "Nepal", 26.6667, 87.6833, "Asia/Kathmandu", listOf("Damak Jhapa")),
        OfflineLocation("Ilam", "Koshi", "Nepal", 26.9089, 87.9263, "Asia/Kathmandu", listOf("Ilam Bazar", "Ilam District")),
        OfflineLocation("Dhankuta", "Koshi", "Nepal", 26.9822, 87.3370, "Asia/Kathmandu", listOf("Dhankuta Bazar", "Dhankuta District")),
        OfflineLocation("Bhojpur", "Koshi", "Nepal", 27.1711, 87.0458, "Asia/Kathmandu", listOf("Bhojpur Bazar", "Bhojpur District")),
        OfflineLocation("Diktel", "Khotang, Koshi", "Nepal", 27.2133, 86.7892, "Asia/Kathmandu", listOf("Khotang", "Khotang District")),
        OfflineLocation("Okhaldhunga", "Koshi", "Nepal", 27.3117, 86.5050, "Asia/Kathmandu", listOf("Okhaldhunga Bazar", "Siddhicharan", "Okhaldhunga District")),
        OfflineLocation("Phidim", "Panchthar, Koshi", "Nepal", 27.1500, 87.7667, "Asia/Kathmandu", listOf("Panchthar", "Panchthar District")),
        OfflineLocation("Khandbari", "Sankhuwasabha, Koshi", "Nepal", 27.3739, 87.2089, "Asia/Kathmandu", listOf("Sankhuwasabha", "Chainpur", "Sankhuwasabha District")),
        OfflineLocation("Salleri", "Solukhumbu, Koshi", "Nepal", 27.4981, 86.5828, "Asia/Kathmandu", listOf("Solukhumbu", "Namche Bazaar", "Lukla", "Solukhumbu District")),
        OfflineLocation("Taplejung", "Koshi", "Nepal", 27.3522, 87.6697, "Asia/Kathmandu", listOf("Fungling", "Taplejung District")),
        OfflineLocation("Myanglung", "Terhathum, Koshi", "Nepal", 27.1333, 87.4333, "Asia/Kathmandu", listOf("Terhathum", "Terhathum District")),
        OfflineLocation("Gaighat", "Udayapur, Koshi", "Nepal", 26.7917, 86.7000, "Asia/Kathmandu", listOf("Udayapur", "Triyuga", "Katari", "Udayapur District")),

        // Madhesh Province
        OfflineLocation("Birgunj", "Parsa, Madhesh", "Nepal", 27.0137, 84.8773, "Asia/Kathmandu", listOf("Parsa", "Birganj", "Parsa District")),
        OfflineLocation("Janakpur", "Dhanusha, Madhesh", "Nepal", 26.7288, 85.9244, "Asia/Kathmandu", listOf("Dhanusha", "Janakpurdham", "Dhanusha District")),
        OfflineLocation("Kalaiya", "Bara, Madhesh", "Nepal", 27.0333, 85.0000, "Asia/Kathmandu", listOf("Bara", "Simara", "Jeetpur Simara", "Bara District")),
        OfflineLocation("Gaur", "Rautahat, Madhesh", "Nepal", 26.7667, 85.2833, "Asia/Kathmandu", listOf("Rautahat", "Chandrapur", "Garuda", "Rautahat District")),
        OfflineLocation("Malangwa", "Sarlahi, Madhesh", "Nepal", 26.8500, 85.5500, "Asia/Kathmandu", listOf("Sarlahi", "Lalbandi", "Barahathwa", "Sarlahi District")),
        OfflineLocation("Jaleshwar", "Mahottari, Madhesh", "Nepal", 26.6458, 85.8000, "Asia/Kathmandu", listOf("Mahottari", "Bardibas", "Gaushala", "Mahottari District")),
        OfflineLocation("Siraha", "Madhesh", "Nepal", 26.6500, 86.2083, "Asia/Kathmandu", listOf("Lahan", "Golbazar", "Mirchaiya", "Siraha District")),
        OfflineLocation("Rajbiraj", "Saptari, Madhesh", "Nepal", 26.5417, 86.7500, "Asia/Kathmandu", listOf("Saptari", "Kanchanrup", "Saptari District")),

        // Lumbini Province
        OfflineLocation("Butwal", "Rupandehi, Lumbini", "Nepal", 27.7000, 83.4500, "Asia/Kathmandu", listOf("Rupandehi", "Butwal Sub-Metropolitan")),
        OfflineLocation("Bhairahawa", "Rupandehi, Lumbini", "Nepal", 27.5000, 83.4500, "Asia/Kathmandu", listOf("Siddharthanagar", "Rupandehi District")),
        OfflineLocation("Lumbini", "Rupandehi, Lumbini", "Nepal", 27.4833, 83.2750, "Asia/Kathmandu", listOf("Lumbini Sanskritik", "Birthplace of Buddha")),
        OfflineLocation("Nepalgunj", "Banke, Lumbini", "Nepal", 28.0500, 81.6167, "Asia/Kathmandu", listOf("Banke", "Kohalpur", "Banke District")),
        OfflineLocation("Tansen", "Palpa, Lumbini", "Nepal", 27.8667, 83.5500, "Asia/Kathmandu", listOf("Palpa", "Palpa District")),
        OfflineLocation("Ghorahi", "Dang, Lumbini", "Nepal", 28.0500, 82.5000, "Asia/Kathmandu", listOf("Dang", "Tulsipur", "Lamahi", "Dang District")),
        OfflineLocation("Taulihawa", "Kapilvastu, Lumbini", "Nepal", 27.5500, 83.0500, "Asia/Kathmandu", listOf("Kapilvastu", "Kapilbastu", "Banganga", "Kapilvastu District")),
        OfflineLocation("Ramgram", "Parasi, Lumbini", "Nepal", 27.5333, 83.6667, "Asia/Kathmandu", listOf("Nawalparasi West", "Parasi", "Sunwal", "Bardaghat", "Parasi District")),
        OfflineLocation("Sandhikharka", "Arghakhanchi, Lumbini", "Nepal", 27.9944, 83.1361, "Asia/Kathmandu", listOf("Arghakhanchi", "Arghakhanchi District")),
        OfflineLocation("Tamghas", "Gulmi, Lumbini", "Nepal", 28.0667, 83.2500, "Asia/Kathmandu", listOf("Gulmi", "Resunga", "Gulmi District")),
        OfflineLocation("Pyuthan Khalanga", "Pyuthan, Lumbini", "Nepal", 28.1000, 82.8833, "Asia/Kathmandu", listOf("Pyuthan", "Bijuwar", "Pyuthan District")),
        OfflineLocation("Liwang", "Rolpa, Lumbini", "Nepal", 28.3000, 82.6333, "Asia/Kathmandu", listOf("Rolpa", "Rolpa District")),
        OfflineLocation("Rukumkot", "Eastern Rukum, Lumbini", "Nepal", 28.6000, 82.6333, "Asia/Kathmandu", listOf("Rukum East", "Eastern Rukum District")),
        OfflineLocation("Gulariya", "Bardiya, Lumbini", "Nepal", 28.2333, 81.3333, "Asia/Kathmandu", listOf("Bardiya", "Bansgadhi", "Bardiya District")),

        // Karnali Province
        OfflineLocation("Birendranagar", "Surkhet, Karnali", "Nepal", 28.6000, 81.6333, "Asia/Kathmandu", listOf("Surkhet", "Surkhet District")),
        OfflineLocation("Narayan", "Dailekh, Karnali", "Nepal", 28.8333, 81.7167, "Asia/Kathmandu", listOf("Dailekh", "Dullu", "Dailekh District")),
        OfflineLocation("Khalanga", "Jajarkot, Karnali", "Nepal", 28.7000, 82.2000, "Asia/Kathmandu", listOf("Jajarkot", "Jajarkot District")),
        OfflineLocation("Salyan Khalanga", "Salyan, Karnali", "Nepal", 28.3667, 82.1667, "Asia/Kathmandu", listOf("Salyan", "Sharada", "Salyan District")),
        OfflineLocation("Musikot", "Western Rukum, Karnali", "Nepal", 28.6333, 82.4833, "Asia/Kathmandu", listOf("Rukum West", "Western Rukum District")),
        OfflineLocation("Jumla Khalanga", "Jumla, Karnali", "Nepal", 29.2747, 82.1839, "Asia/Kathmandu", listOf("Jumla", "Chandannath", "Jumla District")),
        OfflineLocation("Manma", "Kalikot, Karnali", "Nepal", 29.1417, 81.6083, "Asia/Kathmandu", listOf("Kalikot", "Khandachakra", "Kalikot District")),
        OfflineLocation("Gamgadhi", "Mugu, Karnali", "Nepal", 29.5500, 82.1667, "Asia/Kathmandu", listOf("Mugu", "Chhayanath Rara", "Rara", "Mugu District")),
        OfflineLocation("Simikot", "Humla, Karnali", "Nepal", 29.9667, 81.8333, "Asia/Kathmandu", listOf("Humla", "Humla District")),
        OfflineLocation("Dunai", "Dolpa, Karnali", "Nepal", 28.9333, 82.9000, "Asia/Kathmandu", listOf("Dolpa", "Thuli Bheri", "Shey Phoksundo", "Dolpa District")),

        // Sudurpashchim Province
        OfflineLocation("Dhangadhi", "Kailali, Sudurpashchim", "Nepal", 28.6833, 80.6000, "Asia/Kathmandu", listOf("Kailali", "Tikapur", "Attariya", "Godawari", "Kailali District")),
        OfflineLocation("Bhimdatta", "Kanchanpur, Sudurpashchim", "Nepal", 28.9667, 80.1833, "Asia/Kathmandu", listOf("Mahendranagar", "Kanchanpur", "Kanchanpur District")),
        OfflineLocation("Amargadhi", "Dadeldhura, Sudurpashchim", "Nepal", 29.3000, 80.5833, "Asia/Kathmandu", listOf("Dadeldhura", "Dadeldhura District")),
        OfflineLocation("Dasharathchand", "Baitadi, Sudurpashchim", "Nepal", 29.5333, 80.4667, "Asia/Kathmandu", listOf("Baitadi", "Patan Baitadi", "Baitadi District")),
        OfflineLocation("Darchula Khalanga", "Darchula, Sudurpashchim", "Nepal", 29.8500, 80.5333, "Asia/Kathmandu", listOf("Darchula", "Mahakali", "Darchula District")),
        OfflineLocation("Dipayal Silgadhi", "Doti, Sudurpashchim", "Nepal", 29.2667, 80.9333, "Asia/Kathmandu", listOf("Doti", "Doti District")),
        OfflineLocation("Mangalsen", "Achham, Sudurpashchim", "Nepal", 29.1333, 81.2667, "Asia/Kathmandu", listOf("Achham", "Sanfebagar", "Achham District")),
        OfflineLocation("Chainpur", "Bajhang, Sudurpashchim", "Nepal", 29.5500, 81.2000, "Asia/Kathmandu", listOf("Bajhang", "Jayaprithvi", "Bajhang District")),
        OfflineLocation("Martadi", "Bajura, Sudurpashchim", "Nepal", 29.5667, 81.5667, "Asia/Kathmandu", listOf("Bajura", "Badimalika", "Bajura District")),

        // ==========================================
        // MAJOR GLOBAL CITIES
        // ==========================================
        OfflineLocation("New York City", "New York", "United States", 40.7128, -74.0060, "America/New_York", listOf("NYC", "New York")),
        OfflineLocation("Los Angeles", "California", "United States", 34.0522, -118.2437, "America/Los_Angeles", listOf("LA")),
        OfflineLocation("Chicago", "Illinois", "United States", 41.8781, -87.6298, "America/Chicago"),
        OfflineLocation("Houston", "Texas", "United States", 29.7604, -95.3698, "America/Chicago"),
        OfflineLocation("San Francisco", "California", "United States", 37.7749, -122.4194, "America/Los_Angeles", listOf("SF")),
        OfflineLocation("London", "England", "United Kingdom", 51.5074, -0.1278, "Europe/London"),
        OfflineLocation("Paris", "Île-de-France", "France", 48.8566, 2.3522, "Europe/Paris"),
        OfflineLocation("Tokyo", "Kanto", "Japan", 35.6762, 139.6503, "Asia/Tokyo"),
        OfflineLocation("Sydney", "New South Wales", "Australia", -33.8688, 151.2093, "Australia/Sydney"),
        OfflineLocation("Dubai", "Dubai", "United Arab Emirates", 25.2048, 55.2708, "Asia/Dubai"),
        OfflineLocation("New Delhi", "Delhi", "India", 28.6139, 77.2090, "Asia/Kolkata", listOf("Delhi")),
        OfflineLocation("Mumbai", "Maharashtra", "India", 19.0760, 72.8777, "Asia/Kolkata", listOf("Bombay")),
        OfflineLocation("Bengaluru", "Karnataka", "India", 12.9716, 77.5946, "Asia/Kolkata", listOf("Bangalore")),
        OfflineLocation("Kolkata", "West Bengal", "India", 22.5726, 88.3639, "Asia/Kolkata", listOf("Calcutta")),
        OfflineLocation("Toronto", "Ontario", "Canada", 43.6532, -79.3832, "America/Toronto"),
        OfflineLocation("Singapore", "Singapore", "Singapore", 1.3521, 103.8198, "Asia/Singapore")
    )

    /**
     * Search the offline database for matching queries.
     * Matches name, district/state, country, or any alias case-insensitively.
     */
    fun search(query: String, limit: Int = 10): List<OfflineLocation> {
        val cleanQuery = query.trim().lowercase(Locale.ROOT)
        if (cleanQuery.isEmpty()) return emptyList()

        return LOCATIONS
            .asSequence()
            .map { loc ->
                var score = 0
                val locName = loc.name.lowercase(Locale.ROOT)
                val dist = loc.districtOrState.lowercase(Locale.ROOT)

                when {
                    locName == cleanQuery -> score += 100
                    locName.startsWith(cleanQuery) -> score += 80
                    locName.contains(cleanQuery) -> score += 50
                    dist.startsWith(cleanQuery) -> score += 40
                    dist.contains(cleanQuery) -> score += 30
                    loc.aliases.any { it.equals(cleanQuery, ignoreCase = true) } -> score += 70
                    loc.aliases.any { it.startsWith(cleanQuery, ignoreCase = true) } -> score += 45
                    loc.aliases.any { it.contains(cleanQuery, ignoreCase = true) } -> score += 25
                    loc.country.lowercase(Locale.ROOT).startsWith(cleanQuery) -> score += 10
                }
                Pair(loc, score)
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit)
            .toList()
    }

    /**
     * Looks up a bundled location's IANA timezone ID when coordinates match an entry
     * within [toleranceDegrees] (default 0.02°, ~2.2 km).
     */
    fun findTimezoneByCoordinates(
        latitude: Double,
        longitude: Double,
        toleranceDegrees: Double = 0.02
    ): String? {
        if (!latitude.isFinite() || !longitude.isFinite()) return null
        var best: OfflineLocation? = null
        var bestDistSq = Double.MAX_VALUE
        for (loc in LOCATIONS) {
            val dLat = kotlin.math.abs(loc.latitude - latitude)
            if (dLat > toleranceDegrees) continue
            val dLon = kotlin.math.abs(loc.longitude - longitude)
            if (dLon > toleranceDegrees) continue
            val distSq = dLat * dLat + dLon * dLon
            if (distSq < bestDistSq) {
                bestDistSq = distSq
                best = loc
            }
        }
        return best?.timezoneId
    }
}
