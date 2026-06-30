package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUser(id: String): UserEntity?

    @Query("SELECT * FROM users")
    fun getAllUsersFlow(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("SELECT * FROM assets WHERE ownerId = :ownerId")
    fun getAssetsForOwner(ownerId: String): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets")
    fun getAllAssets(): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets WHERE id = :id")
    suspend fun getAssetById(id: Int): AssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: AssetEntity)

    @Query("SELECT * FROM orders")
    fun getAllOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE ownerId = :ownerId")
    fun getOrdersForOwner(ownerId: String): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE inspectorId = :inspectorId")
    fun getOrdersForInspector(inspectorId: String): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE status = 'PENDING_MATCH'")
    fun getPendingOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getOrderById(id: Int): OrderEntity?

    @Query("SELECT * FROM orders WHERE id = :id")
    fun getOrderByIdFlow(id: Int): Flow<OrderEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Update
    suspend fun updateOrder(order: OrderEntity)

    @Query("SELECT * FROM certs WHERE inspectorId = :inspectorId")
    fun getCertsForInspector(inspectorId: String): Flow<List<CertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCert(cert: CertEntity)

    @Update
    suspend fun updateCert(cert: CertEntity)

    @Query("SELECT * FROM eforms WHERE orderId = :orderId")
    suspend fun getEForm(orderId: Int): EFormEntity?

    @Query("SELECT * FROM eforms WHERE orderId = :orderId")
    fun getEFormFlow(orderId: Int): Flow<EFormEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEForm(eform: EFormEntity)

    @Query("SELECT * FROM chat_messages WHERE orderId = :orderId ORDER BY timestamp ASC")
    fun getChatMessages(orderId: Int): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(msg: ChatMessageEntity)
}

@Database(
    entities = [
        UserEntity::class,
        AssetEntity::class,
        OrderEntity::class,
        CertEntity::class,
        EFormEntity::class,
        ChatMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
}
