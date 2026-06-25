package com.example.data

import kotlinx.coroutines.flow.Flow

class BudgetRepository(private val budgetDao: BudgetDao) {
    val categories: Flow<List<CategoryEntity>> = budgetDao.getAllCategoriesFlow()
    val transactions: Flow<List<TransactionEntity>> = budgetDao.getAllTransactionsFlow()

    suspend fun getAllCategories(): List<CategoryEntity> = budgetDao.getAllCategories()

    suspend fun insertCategory(category: CategoryEntity) = budgetDao.insertCategory(category)

    suspend fun updateCategory(category: CategoryEntity) = budgetDao.updateCategory(category)

    suspend fun deleteCategory(id: Int) = budgetDao.deleteCategory(id)

    suspend fun insertTransaction(transaction: TransactionEntity) = budgetDao.insertTransaction(transaction)

    suspend fun deleteTransaction(id: Int) = budgetDao.deleteTransaction(id)

    val savingsGoals: Flow<List<SavingsGoalEntity>> = budgetDao.getAllSavingsGoalsFlow()

    suspend fun insertSavingsGoal(goal: SavingsGoalEntity) = budgetDao.insertSavingsGoal(goal)

    suspend fun updateSavingsGoal(goal: SavingsGoalEntity) = budgetDao.updateSavingsGoal(goal)

    suspend fun deleteSavingsGoal(id: Int) = budgetDao.deleteSavingsGoal(id)
}
