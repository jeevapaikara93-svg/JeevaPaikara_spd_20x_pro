package com.example.data

import com.example.model.AppSettings
import com.example.model.CustomSample
import com.example.model.Patch
import com.example.model.PatchSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class OctapadRepository(private val db: OctapadDatabase) {

    private val patchDao = db.patchDao()
    private val sampleDao = db.customSampleDao()
    private val settingsDao = db.appSettingsDao()

    val patchSummaries: Flow<List<PatchSummary>> = patchDao.observeAllSummaries().map { rows ->
        rows.map { row ->
            PatchSummary(
                patchNumber = row.patchNumber,
                name = row.name,
                category = row.category,
                isModified = row.isModified
            )
        }
    }

    val customSamples: Flow<List<CustomSample>> = sampleDao.observeAll().map { entities ->
        entities.map { e ->
            CustomSample(
                id = e.id,
                displayName = e.displayName,
                filePath = e.filePath,
                mimeType = e.mimeType,
                durationMs = e.durationMs,
                createdAt = e.createdAt
            )
        }
    }

    val appSettings: Flow<AppSettings> = settingsDao.observeSettings().map { entity ->
        if (entity == null) {
            AppSettings()
        } else {
            AppSettings(
                currentPatchNumber = entity.currentPatchNumber.coerceIn(1, FactoryPatchSeeder.TOTAL_PATCHES),
                masterVolume = entity.masterVolume.coerceIn(0f, 1f),
                bpm = entity.bpm.coerceIn(40, 240),
                metronomeEnabled = entity.metronomeEnabled
            )
        }
    }

    suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
        val count = patchDao.getPatchCount()
        if (count < FactoryPatchSeeder.TOTAL_PATCHES) {
            val entities = FactoryPatchSeeder.generateAll800Patches().map { it.toEntity() }
            patchDao.seedIfNeeded(entities)
        }
        if (settingsDao.getSettingsOnce() == null) {
            settingsDao.saveSettings(AppSettingsEntity())
        }
    }

    fun observePatch(patchNumber: Int): Flow<Patch?> {
        return patchDao.observePatch(patchNumber).map { it?.toDomain() }
    }

    suspend fun getPatchOnce(patchNumber: Int): Patch = withContext(Dispatchers.IO) {
        patchDao.getPatchOnce(patchNumber)?.toDomain() ?: FactoryPatchSeeder.createFactoryPatch(patchNumber)
    }

    suspend fun savePatch(patch: Patch) = withContext(Dispatchers.IO) {
        patchDao.savePatch(
            patch.copy(
                isModified = true,
                updatedAt = System.currentTimeMillis()
            ).toEntity()
        )
    }

    suspend fun resetPatchToFactory(patchNumber: Int): Patch = withContext(Dispatchers.IO) {
        val factory = FactoryPatchSeeder.createFactoryPatch(patchNumber)
        patchDao.savePatch(factory.toEntity())
        factory
    }

    suspend fun getAllCustomSamplesOnce(): List<CustomSample> = withContext(Dispatchers.IO) {
        sampleDao.getAllOnce().map { e ->
            CustomSample(
                id = e.id,
                displayName = e.displayName,
                filePath = e.filePath,
                mimeType = e.mimeType,
                durationMs = e.durationMs,
                createdAt = e.createdAt
            )
        }
    }

    suspend fun addCustomSample(sample: CustomSample) = withContext(Dispatchers.IO) {
        sampleDao.insert(
            CustomSampleEntity(
                id = sample.id,
                displayName = sample.displayName,
                filePath = sample.filePath,
                mimeType = sample.mimeType,
                durationMs = sample.durationMs,
                createdAt = sample.createdAt
            )
        )
    }

    suspend fun deleteCustomSample(id: String) = withContext(Dispatchers.IO) {
        sampleDao.deleteById(id)
    }

    suspend fun saveSettings(settings: AppSettings) = withContext(Dispatchers.IO) {
        settingsDao.saveSettings(
            AppSettingsEntity(
                id = 1,
                currentPatchNumber = settings.currentPatchNumber.coerceIn(1, FactoryPatchSeeder.TOTAL_PATCHES),
                masterVolume = settings.masterVolume.coerceIn(0f, 1f),
                bpm = settings.bpm.coerceIn(40, 240),
                metronomeEnabled = settings.metronomeEnabled
            )
        )
    }

    private fun Patch.toEntity(): PatchEntity = PatchEntity(
        patchNumber = patchNumber,
        name = name,
        category = category,
        padsJson = PadJsonCodec.encode(pads),
        isModified = isModified,
        updatedAt = updatedAt
    )

    private fun PatchEntity.toDomain(): Patch = Patch(
        patchNumber = patchNumber,
        name = name,
        category = category,
        pads = PadJsonCodec.decode(padsJson),
        isModified = isModified,
        updatedAt = updatedAt
    )
}
