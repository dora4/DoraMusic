/**
 * File: MusicScanner.kt
 * 文件：MusicScanner.kt
 * Package: site.doramusic.app.media
 * 包名：site.doramusic.app.media
 * Responsibility: Local library scanner: queries MediaStore audio and album/artist/folder data, rebuilds ORM tables by version, maps Cursor rows into Music entities and derives Album/Artist/Folder lists and pinyin sort keys.
 * 职责：本地曲库扫描器：查询 MediaStore 音频与专辑/艺术家/文件夹数据、按版本重建 ORM 表、解析 Cursor 写入 Music 实体并派生 Album/Artist/Folder 列表与拼音排序键。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.media

import android.annotation.SuppressLint
import android.content.Context
import android.database.Cursor
import android.provider.MediaStore
import dora.db.Orm
import dora.db.Transaction
import dora.db.builder.QueryBuilder
import dora.db.builder.WhereBuilder
import dora.db.dao.DaoFactory
import dora.db.table.TableManager
import dora.util.LogUtils
import dora.util.PinyinUtils
import dora.util.TextUtils
import io.reactivex.Observable
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.schedulers.Schedulers
import site.doramusic.app.conf.AppConfig
import site.doramusic.app.db.Album
import site.doramusic.app.db.Artist
import site.doramusic.app.db.Folder
import site.doramusic.app.db.Music
import site.doramusic.app.util.MusicUtils
import site.doramusic.app.util.PrefsManager
import java.io.File
import kotlin.collections.ArrayList

/**
 * Media scanner that scans song files on the phone.
 * 媒体扫描器，用来扫描手机中的歌曲文件。
 *
 * Notes:
 * 说明：
 *
 * MediaStore：
 *     MediaStore.Audio.Media._ID
 *              ↓
 *          Music.songId
 *
 * Local database:
 * 本地数据库：
 *     Music.id
 *
 * Unique file identifier:
 * 文件唯一标识：
 *     Music.data
 *
 * therefore:
 * 因此：
 *
 * 1. songId is the MediaStore song ID
 * 1. songId 是 MediaStore 的歌曲 ID
 * 2. id is the local database primary key
 * 2. id 是本地数据库主键
 * 3. data is the local file path and the de-duplication key when adding songs
 * 3. data 是本地文件路径，也是添加歌曲时的去重依据
 *
 * Albums:
 * 专辑：
 * When scanning Music, write Music.albumName directly from MediaStore.Audio.Media.ALBUM,
 * 扫描 Music 时直接从 MediaStore.Audio.Media.ALBUM 写入 Music.albumName，
 * The Album table is derived by grouping Music by albumId (album_name takes a Music.albumName in the group),
 * Album 表由 Music 按 albumId 分组派生（album_name 取组内 Music.albumName），
 * No longer resolves album names through MediaStore.Albums._ID, avoiding devices where albumId does not match
 * 不再用 MediaStore.Albums._ID 反查专辑名，避免部分机型 albumId 与
 * Albums._ID cannot be joined, so every album shows as "Unknown album".
 * Albums._ID 关联不上导致全部“未知专辑”。
 *
 * Local library scanner: queries MediaStore audio and album/artist/folder data, rebuilds ORM tables by version, maps Cursor rows into Music entities and derives Album/Artist/Folder lists and pinyin sort keys.
 * 本地曲库扫描器：查询 MediaStore 音频与专辑/艺术家/文件夹数据、按版本重建 ORM 表、解析 Cursor 写入 Music 实体并派生 Album/Artist/Folder 列表与拼音排序键。
 * Annotations: @SuppressLint.
 * 注解：@SuppressLint。
 * Main members: projMusic, projAlbum, projArtist, projFolder, DEFENSE_SQL_INJECTION_HEADER, musicDao, artistDao, albumDao.
 * 主要成员：projMusic、projAlbum、projArtist、projFolder、DEFENSE_SQL_INJECTION_HEADER、musicDao、artistDao、albumDao。
 * Key behavior: Queries MediaStore through a ContentResolver; Reads or writes the local ORM/SQLite database.
 * 关键行为：通过 ContentResolver 查询系统媒体库 MediaStore；读写本地 ORM/SQLite 数据库。
 */
@SuppressLint("Range")
object MusicScanner : AppConfig {

    /**
     * Columns queried from MediaStore for songs.
     * MediaStore 音乐查询字段。
     */
    private val projMusic = arrayOf(
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Media._ID,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Media.TITLE,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Media.DATA,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Media.ALBUM_ID,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Media.ALBUM,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Media.ARTIST,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Media.ARTIST_ID,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Media.DURATION
    )

    /**
     * Columns queried from MediaStore for albums.
     * MediaStore 专辑查询字段。
     */
    private val projAlbum = arrayOf(
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Albums.ALBUM,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Albums.NUMBER_OF_SONGS,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Albums._ID,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Albums.ALBUM_ART
    )

    /**
     * Columns queried from MediaStore for artists.
     * MediaStore 歌手查询字段。
     */
    private val projArtist = arrayOf(
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Artists.ARTIST,
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Audio.Artists.NUMBER_OF_TRACKS
    )

    /**
     * Columns queried from MediaStore for folders.
     * MediaStore 文件夹查询字段。
     */
    private val projFolder = arrayOf(
        // Queries MediaStore for audio and album metadata
        // 查询系统媒体库中的音频与专辑元数据
        MediaStore.Files.FileColumns.DATA
    )

    /**
     * Prevents malformed SQL when there is no WHERE clause.
     * 防止没有 WHERE 条件时 SQL 拼接异常。
     */
    private const val DEFENSE_SQL_INJECTION_HEADER = " 1=1 "

    /**
     * music dao: used by getDao, select; initialized to DaoFactory.getDao(Music::class.java).
     * 歌曲 DAO：被 getDao、select 使用；初始值为 DaoFactory.getDao(Music::class.java)。
     */
    private val musicDao = DaoFactory.getDao(Music::class.java)

    /**
     * artist dao: used by getDao; initialized to DaoFactory.getDao(Artist::class.java).
     * 歌手 DAO：被 getDao 使用；初始值为 DaoFactory.getDao(Artist::class.java)。
     */
    private val artistDao = DaoFactory.getDao(Artist::class.java)

    /**
     * album dao: used by getDao; initialized to DaoFactory.getDao(Album::class.java).
     * 专辑 DAO：被 getDao 使用；初始值为 DaoFactory.getDao(Album::class.java)。
     */
    private val albumDao = DaoFactory.getDao(Album::class.java)

    /**
     * folder dao: used by getDao; initialized to DaoFactory.getDao(Folder::class.java).
     * 文件夹 DAO：被 getDao 使用；初始值为 DaoFactory.getDao(Folder::class.java)。
     */
    private val folderDao = DaoFactory.getDao(Folder::class.java)

    /**
     * Rebuild all music-related tables.
     * 重建所有音乐相关表。
     *
     * Note:
     * 注意：
     * Used only in the full scan() call.
     * 只在完整扫描 scan() 中使用。
     *
     * @return the resulting fun
     * @return 返回函数
     */
    private fun recreateTables() {
        Transaction.execute {
            TableManager.recreateTable(Music::class.java)
            TableManager.recreateTable(Artist::class.java)
            TableManager.recreateTable(Album::class.java)
            TableManager.recreateTable(Folder::class.java)
        }
    }

    /**
     * Full scan of local music, rebuilding the music-related databases.
     * 完整扫描本地音乐，并重建音乐相关数据库。
     *
     * This method will:
     * 这个方法会：
     *
     * 1. Save the old favorite state
     * 1. 保存旧收藏状态
     * 2. Rebuild the Music / Artist / Album / Folder tables
     * 2. 重建 Music / Artist / Album / Folder 表
     * 3. Rescan from MediaStore
     * 3. 从 MediaStore 重新扫描
     * 4. Restore favorites based on data
     * 4. 根据 data 恢复收藏
     * 5. Save songs
     * 5. 保存歌曲
     * 6. Save artists
     * 6. 保存歌手
     * 7. Save albums
     * 7. 保存专辑
     * 8. Save folders
     * 8. 保存文件夹
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * - Branches into 6 conditional paths for the different states.
     * - 根据状态分为 6 个条件分支。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting observable list music
     * @return 返回observable<list<music>>
     */
    @JvmStatic
    fun scan(context: Context): Observable<List<Music>> {
        return Observable.fromCallable {
            /**
             * 1. Save the old favorites.
             * 1. 保存旧收藏。
             *
             * Uses the data file path as the unique identifier,
             * 使用 data 文件路径作为唯一标识，
             * because database ids change after the table is rebuilt.
             * 因为数据库 id 在重建表之后会发生变化。
             */
            val oldFavorites = musicDao.select(
                WhereBuilder
                    .create()
                    .addWhereEqualTo(
                        Music.COLUMN_FAVORITE,
                        Music.IS_FAVORITE
                    )
            )
            val favoriteMap = oldFavorites
                .filter {
                    !it.data.isNullOrBlank()
                }
                .associateBy {
                    it.data
                }
            /**
             * 2. Rebuild the table.
             * 2. 重建表。
             */
            try {
                recreateTables()
            } catch (e: Exception) {
                // Keep scanning with the existing schema; a failed rebuild is reported and the insert step may recover it
                // 继续使用现有表结构扫描；重建失败会被记录，插入步骤仍可尝试恢复
                LogUtils.e("MusicScanner", "recreate library tables failed, continue with existing schema", e)
            }
            var musics: List<Music> = emptyList()
            /**
             * 3. Scan and insert Music.
             * 3. 扫描并插入 Music。
             */
            Transaction.execute(Music::class.java) {
                musics = queryMusicLibrary(context, AppConfig.ROUTE_START_FROM_LOCAL)
                /**
                 * 4. Restore the favorite state.
                 * 4. 恢复收藏状态。
                 */
                musics.forEach { music ->
                    val path = music.data
                    if (!path.isNullOrBlank() &&
                        favoriteMap.containsKey(path)
                    ) {
                        music.favorite = Music.IS_FAVORITE
                    }
                }
                /**
                 * 5. Insert the music.
                 * 5. 插入音乐。
                 */
                if (musics.isNotEmpty()) {
                    it.insert(musics)
                }
            }
            /**
             * 6. Sync Artist / Album / Folder.
             * 6. 同步 Artist / Album / Folder。
             */
            if (musics.isNotEmpty()) {
                Transaction.execute {
                    val artists = queryArtists(context)
                    if (artists.isNotEmpty()) {
                        artistDao.insert(artists)
                    }
                    val albums = buildAlbumsFromMusic(musics)
                    if (albums.isNotEmpty()) {
                        albumDao.insert(albums)
                    }
                    val folders = queryMusicFolder(context)
                    if (folders.isNotEmpty()) {
                        folderDao.insert(folders)
                    }
                }
            }
            musics
        }
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
    }

    /**
     * Derives the Album list from the scanned Music list.
     * 由扫描出的 Music 列表派生 Album 列表。
     *
     * Rules:
     * 规则：
     * - Group by Music.albumId (albumId > 0)
     * - 以 Music.albumId 分组（albumId > 0）
     * - album_name takes the first non-empty Music.albumName in the group, falling back to "Unknown album"
     * - album_name 取组内第一条非空 Music.albumName，缺失时兜底“未知专辑”
     * - number_of_songs = number of songs in the library that belong to the album
     * - number_of_songs = 当前库内属于该专辑的歌曲数量
     *
     * This keeps album names consistent with songs and eliminates "Unknown album" entirely.
     * 这样专辑名与歌曲强一致，彻底避免“未知专辑”。
     *
     * @param musics musics collection
     * @param musics musics集合
     * @return the resulting list album
     * @return 返回list<album>
     */
    private fun buildAlbumsFromMusic(musics: List<Music>): List<Album> {
        return musics
            .filter { it.albumId > 0 }
            .groupBy { it.albumId }
            .map { (albumId, groupMusics) ->
                val album = Album()
                album.album_id = albumId
                album.album_name = groupMusics
                    .firstOrNull { !it.albumName.isNullOrBlank() }
                    ?.albumName
                    ?: "<unknown>"
                // number_of_songs = number of songs in the app library belonging to this album
                // number_of_songs = 当前APP库内属于这个专辑的歌曲数量
                album.number_of_songs = groupMusics.size
                album
            }
    }

    /**
     * Queries music.
     * 查询歌曲。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param from from (Int)
     * @param from 从（Int）
     * @return the resulting list music
     * @return 返回list<music>
     */
    @JvmStatic
    fun queryMusicLibrary(
        context: Context,
        from: Int
    ): List<Music> {
        return queryMusicLibrary(
            context,
            null,
            null,
            from
        )
    }

    /**
     * Query music by entry.
     * 根据入口查询音乐。
     *
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * - Branches into 7 conditional paths for the different states.
     * - 根据状态分为 7 个条件分支。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param selections selections collection
     * @param selections selections集合
     * @param selection selection (String?)
     * @param selection selection 参数（类型 String?）
     * @param from from (Int)
     * @param from 从（Int）
     * @return the resulting list music
     * @return 返回list<music>
     */
    @JvmStatic
    fun queryMusicLibrary(
        context: Context,
        selections: String?,
        selection: String?,
        from: Int
    ): List<Music> {
        val sp = PrefsManager(context)
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val cr = context.contentResolver
        val select = StringBuilder(DEFENSE_SQL_INJECTION_HEADER)
        /**
         * File size filter.
         * 文件大小过滤。
         */
        if (sp.getFilterSize()) {
            select.append(
                " AND ${MediaStore.Audio.Media.SIZE} > " +
                        AppConfig.SCANNER_FILTER_SIZE
            )
        }
        /**
         * Duration filter.
         * 时长过滤。
         */
        if (sp.getFilterTime()) {
            select.append(
                " AND ${MediaStore.Audio.Media.DURATION} > " +
                        AppConfig.SCANNER_FILTER_DURATION
            )
        }
        /**
         * Custom SQL condition.
         * 自定义 SQL 条件。
         */
        if (TextUtils.isNotEmpty(selections)) {
            select.append(selections)
        }
        return when (from) {
            /**
             * Local music.
             * 本地音乐。
             */
            AppConfig.ROUTE_START_FROM_LOCAL -> {
                if (musicDao.count() > 0) {
                    musicDao.selectAll()
                } else {
                    getMusicList(
                        cr.query(
                            uri,
                            projMusic,
                            select.toString(),
                            null,
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media.ARTIST_KEY
                        )
                    )
                }
            }
            /**
             * Artists.
             * 歌手。
             */
            AppConfig.ROUTE_START_FROM_ARTIST -> {
                if (musicDao.count() > 0) {
                    queryMusicLibrary(
                        selection,
                        AppConfig.ROUTE_START_FROM_ARTIST
                    )
                } else {
                    getMusicList(
                        cr.query(
                            uri,
                            projMusic,
                            select.toString(),
                            null,
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media.ARTIST_KEY
                        )
                    )
                }
            }
            /**
             * Albums.
             * 专辑。
             */
            AppConfig.ROUTE_START_FROM_ALBUM -> {
                if (musicDao.count() > 0) {
                    queryMusicLibrary(
                        selection,
                        AppConfig.ROUTE_START_FROM_ALBUM
                    )
                } else {
                    getMusicList(
                        cr.query(
                            uri,
                            projMusic,
                            select.toString(),
                            null,
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media.ALBUM_KEY
                        )
                    )
                }
            }
            /**
             * Folders.
             * 文件夹。
             */
            AppConfig.ROUTE_START_FROM_FOLDER -> {
                if (musicDao.count() > 0) {
                    queryMusicLibrary(
                        selection,
                        AppConfig.ROUTE_START_FROM_FOLDER
                    )
                } else {
                    getMusicList(
                        cr.query(
                            uri,
                            projMusic,
                            select.toString(),
                            null,
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media.DATA
                        )
                    )
                }
            }
            /**
             * Favorite.
             * 收藏。
             */
            AppConfig.ROUTE_START_FROM_FAVORITE -> {
                if (musicDao.count() > 0) {
                    queryMusicLibrary(
                        selection,
                        AppConfig.ROUTE_START_FROM_FAVORITE
                    )
                } else {
                    emptyList()
                }
            }
            /**
             * Recently played.
             * 最近播放。
             */
            AppConfig.ROUTE_START_FROM_LATEST -> {
                if (musicDao.count() > 0) {
                    queryMusicLibrary(
                        selection,
                        AppConfig.ROUTE_START_FROM_LATEST
                    )
                } else {
                    emptyList()
                }
            }
            else -> {
                emptyList()
            }
        }
    }

    /**
     * Handles raw query music.
     * 处理raw 查询歌曲。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param selection selection (String?)
     * @param selection selection 参数（类型 String?）
     * @param type type discriminator
     * @param type 类型标识
     * @return the resulting list music
     * @return 返回list<music>
     */
    @JvmStatic
    fun rawQueryMusicDatabase(
        selection: String?,
        type: Int
    ): List<Music> {
        val sql = when (type) {
            AppConfig.ROUTE_START_FROM_ARTIST -> {
                "SELECT * FROM music " +
                        "WHERE ${Music.COLUMN_ARTIST} = ?"
            }
            AppConfig.ROUTE_START_FROM_ALBUM -> {
                "SELECT * FROM music " +
                        "WHERE ${Music.COLUMN_ALBUM_ID} = ?"
            }
            AppConfig.ROUTE_START_FROM_FOLDER -> {
                "SELECT * FROM music " +
                        "WHERE ${Music.COLUMN_FOLDER} = ?"
            }
            AppConfig.ROUTE_START_FROM_FAVORITE -> {
                "SELECT * FROM music " +
                        "WHERE ${Music.COLUMN_FAVORITE} = ?"
            }
            AppConfig.ROUTE_START_FROM_LATEST -> {
                "SELECT * FROM music " +
                        "WHERE ${Music.COLUMN_LAST_PLAY_TIME} > ? " +
                        "ORDER BY ${Music.COLUMN_LAST_PLAY_TIME} DESC " +
                        "LIMIT 100"
            }
            else -> {
                "SELECT * FROM music"
            }
        }
        return if (selection == null) {
            parseCursor(
                Orm.getDB().rawQuery(
                    sql,
                    null
                )
            )
        } else {
            parseCursor(
                Orm.getDB().rawQuery(
                    sql,
                    arrayOf(selection)
                )
            )
        }
    }

    /**
     * Convert a database Cursor into Music.
     * 将数据库 Cursor 转成 Music。
     *
     * @param cursor cursor (Cursor)
     * @param cursor Cursor 参数（类型 Cursor）
     * @return the resulting list music
     * @return 返回list<music>
     */
    private fun parseCursor(
        cursor: Cursor
    ): List<Music> {
        val list = ArrayList<Music>()
        cursor.use {
            while (it.moveToNext()) {
                val music = Music()
                music.id = it.getInt(
                    it.getColumnIndex(
                        Music.COLUMN_ID
                    )
                )
                music.songId = it.getInt(
                    it.getColumnIndex(
                        Music.COLUMN_SONG_ID
                    )
                )
                music.albumId = it.getInt(
                    it.getColumnIndex(
                        Music.COLUMN_ALBUM_ID
                    )
                )
                music.albumName = it.getString(
                    it.getColumnIndex(
                        Music.COLUMN_ALBUM_NAME
                    )
                )
                music.duration = it.getInt(
                    it.getColumnIndex(
                        Music.COLUMN_DURATION
                    )
                )
                music.musicName = it.getString(
                    it.getColumnIndex(
                        Music.COLUMN_MUSIC_NAME
                    )
                )
                music.artist = it.getString(
                    it.getColumnIndex(
                        Music.COLUMN_ARTIST
                    )
                )
                music.data = it.getString(
                    it.getColumnIndex(
                        Music.COLUMN_DATA
                    )
                )
                music.folder = it.getString(
                    it.getColumnIndex(
                        Music.COLUMN_FOLDER
                    )
                )
                music.musicNameKey = it.getString(
                    it.getColumnIndex(
                        Music.COLUMN_MUSIC_NAME_KEY
                    )
                )
                music.artistKey = it.getString(
                    it.getColumnIndex(
                        Music.COLUMN_ARTIST_KEY
                    )
                )
                music.favorite = it.getInt(
                    it.getColumnIndex(
                        Music.COLUMN_FAVORITE
                    )
                )
                music.lastPlayTime = it.getLong(
                    it.getColumnIndex(
                        Music.COLUMN_LAST_PLAY_TIME
                    )
                )
                list.add(music)
            }
        }
        return list
    }

    /**
     * Queries music.
     * 查询歌曲。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param value new value
     * @param value 新值
     * @param type type discriminator
     * @param type 类型标识
     * @return the resulting list music
     * @return 返回list<music>
     */
    @JvmStatic
    fun queryMusicLibrary(
        value: String?,
        type: Int
    ): List<Music> {
        val queryBuilder = createQueryBuilder(value, type)
        return musicDao.select(queryBuilder)
    }

    /**
     * Creates query builder.
     * 创建查询 builder。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param value new value
     * @param value 新值
     * @param type type discriminator
     * @param type 类型标识
     * @return the resulting query builder
     * @return 返回查询 builder
     */
    private fun createQueryBuilder(
        value: String?,
        type: Int
    ): QueryBuilder {
        val whereBuilder = WhereBuilder.create()
        if (value != null) {
            // Branches by state or type to handle each case
            // 按状态或类型分支处理不同场景
            when (type) {
                AppConfig.ROUTE_START_FROM_ARTIST -> {
                    whereBuilder.addWhereEqualTo(
                        Music.COLUMN_ARTIST,
                        value
                    )
                }
                AppConfig.ROUTE_START_FROM_ALBUM -> {
                    whereBuilder.addWhereEqualTo(
                        Music.COLUMN_ALBUM_ID,
                        value
                    )
                }
                AppConfig.ROUTE_START_FROM_FOLDER -> {
                    whereBuilder.addWhereEqualTo(
                        Music.COLUMN_FOLDER,
                        value
                    )
                }
                AppConfig.ROUTE_START_FROM_FAVORITE -> {
                    whereBuilder.addWhereEqualTo(
                        Music.COLUMN_FAVORITE,
                        value
                    )
                }
                AppConfig.ROUTE_START_FROM_LATEST -> {
                    whereBuilder.addWhereEqualTo(
                        Music.COLUMN_LAST_PLAY_TIME,
                        value
                    )
                }
            }
        }
        val builder = QueryBuilder.create().where(whereBuilder)
        if (type == AppConfig.ROUTE_START_FROM_LATEST) {
            builder.orderBy(
                "-${Music.COLUMN_LAST_PLAY_TIME}"
            )
            builder.limit(100)
        }
        return builder
    }

    /**
     * Query song folders.
     * 查询歌曲文件夹。
     *
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting list folder
     * @return 返回list<folder>
     */
    @JvmStatic
    fun queryMusicFolder(
        context: Context
    ): List<Folder> {
        val sp = PrefsManager(context)
        val uri = MediaStore.Files.getContentUri("external")
        val cr = context.contentResolver
        val audioExtensions = listOf(
            "mp3",
            "flac",
            "wav",
            "ape",
            "m4a",
            "aac"
        )
        val likeConditions =
            audioExtensions.joinToString(" OR ") { ext ->
                "${MediaStore.Files.FileColumns.DATA} LIKE '%.$ext'"
            }
        val selection = StringBuilder().apply {
            append(
                "${MediaStore.Files.FileColumns.MEDIA_TYPE} = " +
                        "${MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO}"
            )
            append(" AND (")
            append(likeConditions)
            append(")")
        }
        if (sp.getFilterSize()) {
            selection.append(
                " AND ${MediaStore.Audio.Media.SIZE} > " +
                        AppConfig.SCANNER_FILTER_SIZE
            )
        }
        if (sp.getFilterTime()) {
            selection.append(
                " AND ${MediaStore.Audio.Media.DURATION} > " +
                        AppConfig.SCANNER_FILTER_DURATION
            )
        }
        return if (folderDao.count() > 0) {
            folderDao.selectAll()
        } else {
            getFolderList(
                cr.query(
                    uri,
                    projFolder,
                    selection.toString(),
                    null,
                    null
                )
            )
        }
    }

    /**
     * Query artists.
     * 查询歌手。
     *
     * Notes:
     * 说明：
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting list artist
     * @return 返回list<artist>
     */
    @JvmStatic
    fun queryArtists(
        context: Context
    ): List<Artist> {
        val uri = MediaStore.Audio.Artists.EXTERNAL_CONTENT_URI
        val cr = context.contentResolver
        return if (artistDao.count() > 0) {
            artistDao.selectAll()
        } else {
            getArtistList(
                cr.query(
                    uri,
                    projArtist,
                    null,
                    null,
                    // Queries MediaStore for audio and album metadata
                    // 查询系统媒体库中的音频与专辑元数据
                    MediaStore.Audio.Artists.NUMBER_OF_TRACKS +
                            " DESC"
                )
            )
        }
    }

    /**
     * Query albums.
     * 查询专辑。
     *
     * Prefers the local Album table (albums derive from Music, see scan() / buildAlbumsFromMusic).
     * 优先从本地 Album 表读取（Album 由 Music 派生，见 scan() / buildAlbumsFromMusic）。
     * Only when the local table is empty does it fall back to MediaStore (derived counts are unavailable, fallback only).
     * 仅在本地表为空时，退化为直接查 MediaStore（此时拿不到派生数量，仅兜底）。
     *
     * Notes:
     * 说明：
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting list album
     * @return 返回list<album>
     */
    @JvmStatic
    fun queryAlbums(
        context: Context
    ): List<Album> {
        return if (albumDao.count() > 0) {
            albumDao.selectAll()
        } else {
            val uri = MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI
            val cr = context.contentResolver
            getAlbumList(
                cr.query(
                    uri,
                    projAlbum,
                    null,
                    null,
                    // Queries MediaStore for audio and album metadata
                    // 查询系统媒体库中的音频与专辑元数据
                    MediaStore.Audio.Media.ALBUM_KEY
                )
            )
        }
    }

    /**
     * Convert a MediaStore Cursor into Music.
     * 将 MediaStore Cursor 转成 Music。
     *
     * Important:
     * 重要：
     *
     * MediaStore._ID
     *      ↓
     * Music.songId
     *
     * Music.id is not set.
     * 不设置 Music.id。
     *
     * Music.id is the local database primary key,
     * Music.id 是本地数据库主键，
     * Left to the ORM after the row is inserted into the database.
     * 等插入数据库之后再由 ORM 处理。
     *
     * Also writes Music.albumName (from MediaStore.Audio.Media.ALBUM),
     * 同时写入 Music.albumName（来自 MediaStore.Audio.Media.ALBUM），
     * Used by the album page to derive album names.
     * 供专辑页派生专辑名使用。
     *
     * Notes:
     * 说明：
     * - Wraps risky work in try/catch and degrades instead of throwing.
     * - 用 try/catch 包裹有风险的操作，失败时降级而非抛出异常。
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @param cursor cursor (Cursor?)
     * @param cursor Cursor 参数（类型 Cursor?）
     * @return the resulting list music
     * @return 返回list<music>
     */
    private fun getMusicList(
        cursor: Cursor?
    ): List<Music> {
        val list = ArrayList<Music>()
        if (cursor == null) {
            return list
        }
        cursor.use {
            while (it.moveToNext()) {
                try {
                    val music = Music()
                    // MediaStore ID
                    music.songId = it.getInt(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media._ID
                        )
                    )
                    // File path
                    // 文件路径
                    val filePath = it.getString(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media.DATA
                        )
                    )
                    if (filePath.isNullOrBlank()) {
                        continue
                    }
                    music.data = filePath
                    // Album
                    music.albumId = it.getInt(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media.ALBUM_ID
                        )
                    )
                    // Album name: read from MediaStore together with the song, avoiding later lookup failures
                    // 专辑名称：直接与歌曲一起从 MediaStore 读取，避免后续反查失败
                    val albumName = it.getString(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media.ALBUM
                        )
                    )
                    music.albumName =
                        if (albumName.isNullOrBlank()) {
                            "<unknown>"
                        } else {
                            albumName
                        }
                    // Song title
                    // 歌曲名称
                    music.musicName = it.getString(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media.TITLE
                        )
                    )
                    // Artist
                    // 歌手
                    music.artist = it.getString(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media.ARTIST
                        )
                    )
                    // Duration
                    // 时长
                    val duration = it.getInt(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Media.DURATION
                        )
                    )
                    if (duration > 0) {
                        music.duration = duration
                    } else {
                        // Do not drop the song when it cannot be fetched
                        // 获取不到时不要丢弃歌曲
                        music.duration = 0
                        try {
                            music.duration = MusicUtils.getDuration(filePath)
                        } catch (e: Exception) {
                            // Keep 0, the song is still included in the scan results
                            // 保留 0，歌曲依然加入扫描结果
                            LogUtils.w("MusicScanner", "read duration failed, keep 0: $filePath", e)
                        }
                    }
                    // Folder
                    // 文件夹
                    val separatorIndex = filePath.lastIndexOf(File.separator)
                    music.folder =
                        if (separatorIndex > 0) {
                            filePath.substring(
                                0,
                                separatorIndex
                            )
                        } else {
                            ""
                        }
                    // Pinyin
                    // 拼音
                    music.musicNameKey =
                        PinyinUtils.getPinyinFromSentence(
                            music.musicName
                        )
                    music.artistKey =
                        PinyinUtils.getPinyinFromSentence(
                            music.artist
                        )
                    list.add(music)
                } catch (e: Exception) {
                    // A single song failing does not affect other songs
                    // 单首歌曲失败，不影响其他歌曲
                    LogUtils.w("MusicScanner", "skip malformed song row from MediaStore", e)
                }
            }
        }
        return list
    }

    /**
     * Returns album list.
     * 返回专辑列表。
     * Notes:
     * 说明：
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * @param cursor cursor (Cursor?)
     * @param cursor Cursor 参数（类型 Cursor?）
     * @return the resulting list album
     * @return 返回list<album>
     */
    private fun getAlbumList(cursor: Cursor?): List<Album> {
        val list = ArrayList<Album>()
        if (cursor == null) {
            return list
        }
        cursor.use {
            while (it.moveToNext()) {
                val album = Album()
                album.album_name =
                    it.getString(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Albums.ALBUM
                        )
                    )
                album.album_id =
                    it.getInt(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Albums._ID
                        )
                    )
                album.number_of_songs =
                    it.getInt(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Albums.NUMBER_OF_SONGS
                        )
                    )
                album.album_cover_path =
                    it.getString(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Albums.ALBUM_ART
                        )
                    )
                list.add(album)
            }
        }
        return list
    }

    /**
     * Returns artist list.
     * 返回歌手列表。
     * Notes:
     * 说明：
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * @param cursor cursor (Cursor?)
     * @param cursor Cursor 参数（类型 Cursor?）
     * @return the resulting list artist
     * @return 返回list<artist>
     */
    private fun getArtistList(
        cursor: Cursor?
    ): List<Artist> {
        val list = ArrayList<Artist>()
        if (cursor == null) {
            return list
        }
        cursor.use {
            while (it.moveToNext()) {
                val artist = Artist()
                artist.name =
                    it.getString(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Artists.ARTIST
                        )
                    )
                artist.number_of_tracks =
                    it.getInt(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Audio.Artists.NUMBER_OF_TRACKS
                        )
                    )
                list.add(artist)
            }
        }
        return list
    }

    /**
     * Returns folder list.
     * 返回文件夹列表。
     * Notes:
     * 说明：
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param cursor cursor (Cursor?)
     * @param cursor Cursor 参数（类型 Cursor?）
     * @return the resulting list folder
     * @return 返回list<folder>
     */
    private fun getFolderList(
        cursor: Cursor?
    ): List<Folder> {
        val list = ArrayList<Folder>()
        if (cursor == null) {
            return list
        }
        cursor.use {
            while (it.moveToNext()) {
                val filePath =
                    it.getString(
                        it.getColumnIndex(
                            // Queries MediaStore for audio and album metadata
                            // 查询系统媒体库中的音频与专辑元数据
                            MediaStore.Files.FileColumns.DATA
                        )
                    )
                if (filePath.isNullOrBlank()) {
                    continue
                }
                val separatorIndex =
                    filePath.lastIndexOf(
                        File.separator
                    )
                if (separatorIndex <= 0) {
                    continue
                }
                val folderPath =
                    filePath.substring(
                        0,
                        separatorIndex
                    )
                val folder = Folder()
                folder.path = folderPath
                folder.name =
                    folderPath.substringAfterLast(
                        File.separator
                    )
                list.add(folder)
            }
        }
        return list
    }

    /**
     * Scans MediaStore only.
     * 仅扫描 MediaStore。
     *
     * Does not modify the database.
     * 不修改数据库。
     *
     * Mainly used for:
     * 主要用于：
     *
     * ScanMusicFragment
     *
     * Make the user scan first:
     * 让用户先扫描：
     *
     * MediaStore
     *      ↓
     * List<Music>
     *      ↓
     * User selection
     * 用户选择
     *      ↓
     * addSelectedSongs()
     *
     * Notes:
     * 说明：
     * - Reads or writes persisted preferences.
     * - 读写本地持久化偏好设置。
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @return the resulting list music
     * @return 返回list<music>
     */
    @JvmStatic
    fun scanMediaStore(
        context: Context
    ): List<Music> {
        val sp = PrefsManager(context)
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val cr = context.contentResolver
        val select =
            StringBuilder(
                DEFENSE_SQL_INJECTION_HEADER
            )
        /**
         * File size filter.
         * 文件大小过滤。
         */
        if (sp.getFilterSize()) {
            select.append(
                " AND ${MediaStore.Audio.Media.SIZE} > " +
                        AppConfig.SCANNER_FILTER_SIZE
            )
        }
        /**
         * Duration filter.
         * 时长过滤。
         */
        if (sp.getFilterTime()) {
            select.append(
                " AND ${MediaStore.Audio.Media.DURATION} > " +
                        AppConfig.SCANNER_FILTER_DURATION
            )
        }
        /**
         * Execute the MediaStore query.
         * 执行 MediaStore 查询。
         */
        return getMusicList(
            cr.query(
                uri,
                projMusic,
                select.toString(),
                null,
                // Queries MediaStore for audio and album metadata
                // 查询系统媒体库中的音频与专辑元数据
                MediaStore.Audio.Media.ARTIST_KEY
            )
        )
    }

    /**
     * Save the user-selected songs to the local database.
     * 将用户选择的歌曲保存到本地数据库。
     *
     * Rules:
     * 规则：
     *
     * 1. Do not rebuild the music table
     * 1. 不重建 music 表
     * 2. Add only the songs the user selected
     * 2. 只添加用户选择的歌曲
     * 3. data serves as the unique file identifier
     * 3. data 作为文件唯一标识
     * 4. Duplicate songs inside the current selection are de-duplicated automatically
     * 4. 当前选择内部重复歌曲自动去重
     * 5. Sync Artist
     * 5. 同步 Artist
     * 6. Sync Album (derived from the newly added Music)
     * 6. 同步 Album（由新增 Music 派生）
     * 7. Sync Folder
     * 7. 同步 Folder
     *
     * @return number of songs actually added
     * @return 实际新增歌曲数量
     *
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @param songs songs collection
     * @param songs songs集合
     */
    @JvmStatic
    fun addSelectedSongs(
        songs: List<Music>
    ): Int {
        if (songs.isEmpty()) {
            return 0
        }
        var addedSongs = emptyList<Music>()
        /**
         * Insert Music.
         * 插入 Music。
         */
        Transaction.execute {
            /**
             * Query file paths that already exist in the database.
             * 查询数据库中已经存在的文件路径。
             */
            val existingPaths =
                musicDao
                    .selectAll()
                    .mapNotNull {
                        it.data
                    }
                    .toHashSet()
            /**
             * New songs.
             * 新歌曲。
             *
             * data: absolute file path
             * data：文件绝对路径
             *
             * as the unique identifier.
             * 作为唯一标识。
             */
            val newSongs =
                songs
                    .filter { song ->
                        !song.data.isNullOrBlank() &&
                                !existingPaths.contains(
                                    song.data
                                )
                    }
                    .distinctBy {
                        it.data
                    }
            if (newSongs.isEmpty()) {
                return@execute
            }
            /**
             * Insert into the database.
             * 插入数据库。
             */
            musicDao.insert(newSongs)
            addedSongs = newSongs
        }
        if (addedSongs.isEmpty()) {
            return 0
        }
        Transaction.execute {
            val existingArtists =
                artistDao
                    .selectAll()
                    .mapNotNull {
                        it.name
                    }
                    .toHashSet()
            val artists =
                addedSongs
                    .filter {
                        !it.artist.isNullOrBlank()
                    }
                    .groupBy {
                        it.artist!!
                    }
                    .filterKeys {
                        !existingArtists.contains(
                            it
                        )
                    }
                    .map { (artistName, group) ->
                        val artist = Artist()
                        artist.name = artistName
                        artist.number_of_tracks =
                            group.size
                        artist
                    }
            if (artists.isNotEmpty()) {
                artistDao.insert(artists)
            }
            val existingAlbums =
                albumDao
                    .selectAll()
                    .map {
                        it.album_id
                    }
                    .toHashSet()
            val albums =
                buildAlbumsFromMusic(addedSongs)
                    .filter {
                        !existingAlbums.contains(it.album_id)
                    }
            if (albums.isNotEmpty()) {
                albumDao.insert(albums)
            }
            val existingFolders =
                folderDao
                    .selectAll()
                    .mapNotNull {
                        it.path
                    }
                    .toHashSet()
            val folders =
                addedSongs
                    .filter {
                        !it.folder.isNullOrBlank()
                    }
                    .groupBy {
                        it.folder
                    }
                    .filterKeys {
                        !existingFolders.contains(
                            it
                        )
                    }
                    .map { (path, group) ->
                        val folder =
                            Folder()
                        folder.path = path
                        folder.name = path.substringAfterLast(File.separator)
                        folder
                    }
            if (folders.isNotEmpty()) {
                folderDao.insert(
                    folders
                )
            }
        }
        return addedSongs.size
    }

    /**
     * Delete the given song and its related info.
     * 删除指定歌曲及其关联信息。
     *
     * Rules:
     * 规则：
     * 1. Delete music records by data (file path) to avoid accidental deletion when ids change.
     * 1. 按 data(文件路径) 删除 music 记录，避免 id 变化导致误删。
     * 2. If the deleted song is currently playing, the caller stops playback first.
     * 2. 若删除的是当前正在播放的歌曲，由调用方先停止播放。
     * 3. Sync Album / Artist / Folder:
     * 3. 同步 Album / Artist / Folder：
     * - Songs remain in the category: only decrement the song count by 1
     * - 该分类下还有歌：仅把歌曲数 -1
     * - No songs left in the category: delete the category
     * - 该分类下没歌了：删除该分类
     *
     * @return whether deletion succeeded
     * @return 是否删除成功
     *
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * - Branches into 8 conditional paths for the different states.
     * - 根据状态分为 8 个条件分支。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     */
    @JvmStatic
    fun deleteMusicFile(context: Context, music: Music): Boolean {
        if (music.data.isNullOrBlank()) return false
        var ok = false
        Transaction.execute {
            val path = music.data!!
            // Capture the song's category info before deleting, for later syncing
            // 删除前先取出该歌曲的分类信息，用于后续同步
            val target = musicDao.select(
                WhereBuilder.create().addWhereEqualTo(Music.COLUMN_DATA, path)
            ).firstOrNull() ?: return@execute
            // 1. Delete songs
            // 1. 删除歌曲
            ok = musicDao.delete(
                WhereBuilder.create().addWhereEqualTo(Music.COLUMN_DATA, path)
            )
            if (!ok) return@execute
            // 2. Sync Album
            // 2. 同步 Album
            if (target.albumId > 0) {
                val left = musicDao.select(
                    WhereBuilder.create().addWhereEqualTo(Music.COLUMN_ALBUM_ID, target.albumId)
                )
                if (left.isEmpty()) {
                    albumDao.delete(
                        WhereBuilder.create().addWhereEqualTo(Album.COLUMN_ALBUM_ID, target.albumId)
                    )
                } else {
                    updateAlbumCount(target.albumId, left.size)
                }
            }
            // 3. Sync Artist
            // 3. 同步 Artist
            if (!target.artist.isNullOrBlank()) {
                val left = musicDao.select(
                    WhereBuilder.create().addWhereEqualTo(Music.COLUMN_ARTIST, target.artist)
                )
                if (left.isEmpty()) {
                    artistDao.delete(
                        WhereBuilder.create().addWhereEqualTo(Artist.COLUMN_ARTIST_NAME, target.artist)
                    )
                } else {
                    updateArtistCount(target.artist!!, left.size)
                }
            }
            // 4. Sync Folder
            // 4. 同步 Folder
            if (!target.folder.isNullOrBlank()) {
                val left = musicDao.select(
                    WhereBuilder.create().addWhereEqualTo(Music.COLUMN_FOLDER, target.folder)
                )
                if (left.isEmpty()) {
                    folderDao.delete(
                        WhereBuilder.create().addWhereEqualTo(Folder.COLUMN_FOLDER_PATH, target.folder)
                    )
                }
            }
        }
        return ok
    }

    /**
     * Updates album count.
     * 更新专辑数量。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param albumId album identifier
     * @param albumId 专辑标识符
     * @param count number of items
     * @param count 条目数量
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateAlbumCount(albumId: Int, count: Int) {
        val album = albumDao.select(
            WhereBuilder.create().addWhereEqualTo(Album.COLUMN_ALBUM_ID, albumId)
        ).firstOrNull() ?: return
        album.number_of_songs = count
        albumDao.update(album)
    }

    /**
     * Updates artist count.
     * 更新歌手数量。
     * Notes:
     * 说明：
     * - Reads or writes the local ORM/SQLite database.
     * - 读写本地 ORM/SQLite 数据库。
     * @param artistName artist name (String)
     * @param artistName 歌手名称（String）
     * @param count number of items
     * @param count 条目数量
     * @return the resulting fun
     * @return 返回函数
     */
    private fun updateArtistCount(artistName: String, count: Int) {
        val artist = artistDao.select(
            WhereBuilder.create().addWhereEqualTo(Artist.COLUMN_ARTIST_NAME, artistName)
        ).firstOrNull() ?: return
        artist.number_of_tracks = count
        artistDao.update(artist)
    }
}
