package com.northfield.coatcrew.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PaintBidDao {

    @Transaction
    @Query("SELECT * FROM painting_bids ORDER BY updatedAtEpochMs DESC")
    fun observeAllBids(): Flow<List<BidWithSurfaces>>

    @Transaction
    @Query("SELECT * FROM painting_bids WHERE id = :bidId LIMIT 1")
    suspend fun getBidWithSurfaces(bidId: String): BidWithSurfaces?

    @Upsert
    suspend fun upsertBid(bid: PaintBidEntity)

    @Upsert
    suspend fun upsertSurfaces(surfaces: List<PaintSurfaceEntity>)

    @Query("DELETE FROM painting_surfaces WHERE bidId = :bidId AND id NOT IN (:keepIds)")
    suspend fun deleteRemovedSurfaces(bidId: String, keepIds: List<String>)

    @Query("DELETE FROM painting_surfaces WHERE bidId = :bidId")
    suspend fun deleteAllSurfacesForBid(bidId: String)

    @Transaction
    suspend fun saveBidWithSurfaces(bid: PaintBidEntity, surfaces: List<PaintSurfaceEntity>) {
        upsertBid(bid)
        if (surfaces.isEmpty()) {
            deleteAllSurfacesForBid(bid.id)
        } else {
            deleteRemovedSurfaces(bid.id, surfaces.map { it.id })
            upsertSurfaces(surfaces)
        }
    }

    @Query("DELETE FROM painting_bids WHERE id = :bidId")
    suspend fun deleteBidById(bidId: String)

    @Query("SELECT * FROM paint_sku_presets ORDER BY brand ASC, productName ASC")
    fun observeCustomPresets(): Flow<List<PaintSkuPresetEntity>>

    @Upsert
    suspend fun upsertCustomPreset(preset: PaintSkuPresetEntity)
}
