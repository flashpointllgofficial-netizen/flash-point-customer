package com.flashpoint.customer.data

import com.google.firebase.database.FirebaseDatabase

object Db {
    val db: FirebaseDatabase by lazy {
        FirebaseDatabase.getInstance("https://flashpoint-57a82-default-rtdb.firebaseio.com")
    }
}
