package com.smartexpense.data.model

import androidx.room.Embedded
import androidx.room.Relation
import com.smartexpense.data.entity.CategoryEntity
import com.smartexpense.data.entity.ExpenseEntity
import com.smartexpense.data.entity.PaymentMethodEntity

data class ExpenseWithDetails(
    @Embedded
    val expense: ExpenseEntity,

    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity?,

    @Relation(
        parentColumn = "paymentMethodId",
        entityColumn = "id"
    )
    val paymentMethod: PaymentMethodEntity?
)
