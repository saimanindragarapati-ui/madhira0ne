package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.MarketCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        BusinessEntity::class,
        ProductEntity::class,
        OrderEntity::class,
        AddressEntity::class,
        ReviewEntity::class,
        SupportTicketEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun marketplaceDao(): MarketplaceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "madhira_one_database"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Pre-seed catalog on first run
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { database ->
                                    DefaultCatalogue.seedCatalogue(database.marketplaceDao())
                                }
                            }
                        }

                        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                            super.onDestructiveMigration(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { database ->
                                    DefaultCatalogue.seedCatalogue(database.marketplaceDao())
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

object DefaultCatalogue {
    suspend fun seedCatalogue(dao: MarketplaceDao) {
        val businesses = listOf(
            BusinessEntity(
                id = "b1",
                name = "Madhira Biryani House",
                tagline = "Famous Dum Biryanis & Andhra Spiced Starters",
                category = MarketCategory.FOOD.name,
                cuisine = "Biryani, Andhra, Mughlai",
                address = "Main Road, Near Old Bus Stand, Madhira",
                latitude = 16.9188,
                longitude = 80.3675,
                rating = 4.7,
                reviewCount = 384,
                basePrepTimeMinutes = 20,
                deliveryRadiusKm = 8.0,
                minOrderAmount = 149.0,
                isVegOnly = false,
                isOpen = true,
                isVerified = true,
                bannerOffer = "50% OFF up to ₹100",
                priceForTwo = 350,
                imageUrl = "biryani"
            ),
            BusinessEntity(
                id = "b2",
                name = "Sri Krishna Vilas (Pure Veg)",
                tagline = "Crispy Dosas, Idlis & Traditional Filter Coffee",
                category = MarketCategory.FOOD.name,
                cuisine = "South Indian, Tiffins, Breakfast",
                address = "Station Road, Opp Railway Gate, Madhira",
                latitude = 16.9210,
                longitude = 80.3690,
                rating = 4.6,
                reviewCount = 520,
                basePrepTimeMinutes = 15,
                deliveryRadiusKm = 7.0,
                minOrderAmount = 99.0,
                isVegOnly = true,
                isOpen = true,
                isVerified = true,
                bannerOffer = "Free Filter Coffee with Meals",
                priceForTwo = 180,
                imageUrl = "tiffins"
            ),
            BusinessEntity(
                id = "b3",
                name = "Grand Kakatiya Family Dining",
                tagline = "Authentic Andhra Thali, Natu Kodi & Curries",
                category = MarketCategory.FOOD.name,
                cuisine = "Andhra, North Indian, Chinese",
                address = "Wyra Road Junction, Madhira",
                latitude = 16.9150,
                longitude = 80.3640,
                rating = 4.5,
                reviewCount = 295,
                basePrepTimeMinutes = 25,
                deliveryRadiusKm = 9.0,
                minOrderAmount = 199.0,
                isVegOnly = false,
                isOpen = true,
                isVerified = true,
                bannerOffer = "Flat ₹75 OFF on Orders > ₹399",
                priceForTwo = 450,
                imageUrl = "curry"
            ),
            BusinessEntity(
                id = "b4",
                name = "Royal Fast Food & Bakery",
                tagline = "Juicy Shawarmas, Burgers, Pizzas & Fresh Cakes",
                category = MarketCategory.FOOD.name,
                cuisine = "Fast Food, Bakery, Desserts",
                address = "Gandhi Chowk, Madhira",
                latitude = 16.9195,
                longitude = 80.3660,
                rating = 4.4,
                reviewCount = 210,
                basePrepTimeMinutes = 18,
                deliveryRadiusKm = 6.0,
                minOrderAmount = 120.0,
                isVegOnly = false,
                isOpen = true,
                isVerified = true,
                bannerOffer = "Buy 1 Get 1 on Shawarma",
                priceForTwo = 220,
                imageUrl = "fastfood"
            ),
            BusinessEntity(
                id = "b5",
                name = "Madhira Super Bazaar & Kirana",
                tagline = "Daily Groceries, Pulses, Oils & Spices at Wholesale Rates",
                category = MarketCategory.GROCERY.name,
                cuisine = "Kirana, Rice & Dal, Cooking Essentials",
                address = "Market Yard, Madhira",
                latitude = 16.9220,
                longitude = 80.3710,
                rating = 4.8,
                reviewCount = 640,
                basePrepTimeMinutes = 10,
                deliveryRadiusKm = 10.0,
                minOrderAmount = 199.0,
                isVegOnly = true,
                isOpen = true,
                isVerified = true,
                bannerOffer = "15-Min Express Delivery",
                priceForTwo = 500,
                imageUrl = "grocery"
            ),
            BusinessEntity(
                id = "b6",
                name = "Rythu Fresh Mandi (Veg & Fruits)",
                tagline = "Direct Farm Fresh Daily Vegetables & Country Fruits",
                category = MarketCategory.GROCERY.name,
                cuisine = "Fresh Vegetables, Fruits, Greens",
                address = "Rythu Bazaar Complex, Madhira",
                latitude = 16.9170,
                longitude = 80.3650,
                rating = 4.6,
                reviewCount = 180,
                basePrepTimeMinutes = 12,
                deliveryRadiusKm = 7.5,
                minOrderAmount = 99.0,
                isVegOnly = true,
                isOpen = true,
                isVerified = true,
                bannerOffer = "Fresh Morning Harvest",
                priceForTwo = 200,
                imageUrl = "vegetables"
            ),
            BusinessEntity(
                id = "b7",
                name = "Apollo & Local Medical Pharmacy",
                tagline = "Genuine Medicines, First Aid, Baby Care & Health Monitors",
                category = MarketCategory.MEDICAL.name,
                cuisine = "Medicines, Health Wellness, Baby Care",
                address = "Hospital Road, Madhira",
                latitude = 16.9180,
                longitude = 80.3685,
                rating = 4.9,
                reviewCount = 412,
                basePrepTimeMinutes = 10,
                deliveryRadiusKm = 12.0,
                minOrderAmount = 50.0,
                isVegOnly = true,
                isOpen = true,
                isVerified = true,
                bannerOffer = "20% OFF on Prescriptions",
                priceForTwo = 300,
                imageUrl = "pharmacy"
            )
        )
        dao.insertBusinesses(businesses)

        val products = listOf(
            // Food - Madhira Biryani House (b1)
            ProductEntity("p1", "b1", "Special Chicken Dum Biryani", "Aromatic long grain basmati rice cooked with tender marinated chicken & fragrant local spices. Served with Mirchi ka Salan & Raita.", "Biryani", 240.0, 199.0, false, true, 45, 20, "biryani", "SKU-B1-01"),
            ProductEntity("p2", "b1", "Gongura Chicken Biryani", "Signature regional Andhra style tangy and spicy gongura marinated chicken layered with spiced biryani rice.", "Biryani", 260.0, 229.0, false, true, 30, 20, "biryani", "SKU-B1-02"),
            ProductEntity("p3", "b1", "Paneer Dum Biryani", "Fresh malai paneer cubes slow-cooked with aromatic saffron basmati rice and roasted cashews.", "Biryani", 210.0, 179.0, true, true, 25, 15, "biryani", "SKU-B1-03"),
            ProductEntity("p4", "b1", "Chicken 65 Crispy Starter", "Deep fried tender chicken bites tossed in curry leaves, green chillies & spicy curd masala.", "Starters", 190.0, 169.0, false, true, 40, 15, "starter", "SKU-B1-04"),
            ProductEntity("p5", "b1", "Mirchi Bajji with Onion Salad (4 Pcs)", "Authentic street style stuffed green chilli fritters served hot with lemon onion garnish.", "Snacks", 60.0, 50.0, true, true, 60, 10, "snack", "SKU-B1-05"),

            // Food - Sri Krishna Vilas (b2)
            ProductEntity("p6", "b2", "Ghee Karam Dosa", "Golden crisp dosa roasted in pure desi ghee with spicy Andhra garlic red chilli paste and roasted chana chutney.", "Breakfast & Tiffins", 70.0, 60.0, true, true, 80, 10, "dosa", "SKU-B2-01"),
            ProductEntity("p7", "b2", "MLA Pesarattu with Upma", "Traditional whole green gram crepe stuffed with savoury ginger upma and spicy allam (ginger) chutney.", "Breakfast & Tiffins", 80.0, 70.0, true, true, 50, 12, "pesarattu", "SKU-B2-02"),
            ProductEntity("p8", "b2", "Ghee Sambar Idli (3 Pcs)", "Piping hot fluffy steamed rice cakes submerged in rich aromatic lentil vegetable sambar.", "Breakfast & Tiffins", 55.0, 45.0, true, true, 100, 8, "idli", "SKU-B2-03"),
            ProductEntity("p9", "b2", "Crispy Medu Vada (2 Pcs)", "Crispy golden fried lentil donuts served with peanut chutney and piping hot sambar.", "Breakfast & Tiffins", 50.0, 40.0, true, true, 70, 8, "vada", "SKU-B2-04"),
            ProductEntity("p10", "b2", "Authentic Kumbakonam Degree Filter Coffee", "Freshly brewed chicory blend decoction mixed with rich creamy frothy milk.", "Beverages", 35.0, 30.0, true, true, 120, 5, "coffee", "SKU-B2-05"),

            // Food - Grand Kakatiya (b3)
            ProductEntity("p11", "b3", "Full Andhra Thali Meals", "Steamed rice, Gunpowder Pudi, Ghee, Sambar, Rasam, Majjiga Pulusu, 2 Veg Curries, Papad, Curd & Sweet.", "Thali", 150.0, 130.0, true, true, 60, 15, "thali", "SKU-B3-01"),
            ProductEntity("p12", "b3", "Natu Kodi (Country Chicken) Pulusu", "Country chicken simmered in a fiery, peppery Andhra village style gravy with shallots.", "Curries", 260.0, 230.0, false, true, 20, 25, "curry", "SKU-B3-02"),
            ProductEntity("p13", "b3", "Butter Naan & Kaju Paneer Combo", "Two soft butter tandoori naans served with rich cashew paneer gravy and pickled onions.", "Combos", 220.0, 189.0, true, true, 35, 20, "combo", "SKU-B3-03"),

            // Food - Royal Fast Food (b4)
            ProductEntity("p14", "b4", "Classic Chicken Rumali Shawarma", "Tender grilled spiced chicken with garlic toum sauce and pickles wrapped in soft rumali roti.", "Shawarma", 120.0, 99.0, false, true, 50, 10, "shawarma", "SKU-B4-01"),
            ProductEntity("p15", "b4", "Crispy Chicken Zinger Burger", "Crispy spiced chicken breast fillet in toasted sesame bun with lettuce and cheesy mayo.", "Burgers", 140.0, 119.0, false, true, 40, 12, "burger", "SKU-B4-02"),
            ProductEntity("p16", "b4", "Double Cheese Farmhouse Pizza (8 Inch)", "Loaded with mozzarella, sweet corn, bell peppers, tomatoes and olives on fresh crust.", "Pizza", 220.0, 179.0, true, true, 30, 20, "pizza", "SKU-B4-03"),

            // Grocery - Madhira Super Bazaar (b5)
            ProductEntity("p17", "b5", "Sona Masoori Premium Rice (25 Kg Bag)", "Aged supreme quality lightweight rice grains, perfectly polished for daily meals.", "Rice & Flours", 1450.0, 1320.0, true, true, 100, 5, "rice", "SKU-B5-01"),
            ProductEntity("p18", "b5", "Freedom Refined Sunflower Oil (1 Litre)", "Pure vitamin A & D enriched light cooking sunflower oil pouch.", "Oils & Ghee", 135.0, 122.0, true, true, 150, 5, "oil", "SKU-B5-02"),
            ProductEntity("p19", "b5", "Aashirvaad Shudh Chakki Atta (5 Kg)", "100% whole wheat flour for soft fluffy rotis with natural dietary fiber.", "Rice & Flours", 260.0, 235.0, true, true, 80, 5, "atta", "SKU-B5-03"),
            ProductEntity("p20", "b5", "Unpolished Toor Dal (1 Kg)", "Nutrient rich unpolished split pigeon peas dal for aromatic village sambar.", "Dals & Pulses", 160.0, 145.0, true, true, 90, 5, "dal", "SKU-B5-04"),

            // Groceries - Rythu Mandi (b6)
            ProductEntity("p21", "b6", "Farm Fresh Desi Tomatoes (1 Kg)", "Plump red juicy local field tomatoes freshly picked this morning.", "Vegetables", 30.0, 24.0, true, true, 120, 5, "tomato", "SKU-B6-01"),
            ProductEntity("p22", "b6", "Fresh Red Onions (1 Kg)", "Medium sized pungent fresh Indian cooking onions.", "Vegetables", 40.0, 32.0, true, true, 150, 5, "onion", "SKU-B6-02"),
            ProductEntity("p23", "b6", "Fresh Palak (Spinach) Leaves (3 Bunches)", "Crisp tender leafy greens cleaned and sorted.", "Greens", 30.0, 20.0, true, true, 50, 5, "spinach", "SKU-B6-03"),

            // Pharmacy - Apollo Pharmacy (b7)
            ProductEntity("p24", "b7", "Dolo 650mg Tablets (Strip of 15)", "Effective paracetamol for fever and body ache relief.", "Medicines", 35.0, 30.0, true, true, 200, 5, "medicine", "SKU-B7-01"),
            ProductEntity("p25", "b7", "Electral ORS Hydration Sachet (Orange 21.8g)", "WHO formula electrolyte oral rehydration salts for energy & recovery.", "Health", 22.0, 20.0, true, true, 300, 5, "ors", "SKU-B7-02"),
            ProductEntity("p26", "b7", "Dettol Antiseptic Liquid (250 ml)", "Trusted antiseptic first aid disinfectant for cuts and hygiene.", "First Aid", 130.0, 118.0, true, true, 80, 5, "dettol", "SKU-B7-03")
        )
        dao.insertProducts(products)

        // Seed default addresses
        val defaultAddresses = listOf(
            AddressEntity(
                id = "addr_1",
                title = "Home",
                fullAddress = "Door No 4-82, Near Ramalayam Temple, Madhira",
                landmark = "Opposite Ramalayam Arch",
                latitude = 16.9192,
                longitude = 80.3668,
                isDefault = true
            ),
            AddressEntity(
                id = "addr_2",
                title = "Shop / Work",
                fullAddress = "Shop 12, Commercial Complex, Station Road, Madhira",
                landmark = "Near SBI ATM",
                latitude = 16.9205,
                longitude = 80.3682,
                isDefault = false
            )
        )
        for (addr in defaultAddresses) {
            dao.insertAddress(addr)
        }
    }
}
