/**
 * File: MusicUtils.java
 * 文件：MusicUtils.java
 * Package: site.doramusic.app.util
 * 包名：site.doramusic.app.util
 * Responsibility: Music utilities: formats playback time, reads/caches album covers from MediaStore, clears the cover cache, converts byte units and resolves audio durations.
 * 职责：音乐工具类：格式化播放时间、从 MediaStore 快速读取/缓存专辑封面、清理封面缓存、字节单位换算与音频时长获取。
 * Role: Media playback
 * 角色：媒体播放
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.util;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.IOException;
import java.text.DecimalFormat;
import java.util.HashMap;

/**
 * MusicUtils — Media playback.
 * MusicUtils — 媒体播放。
 * Music utilities: formats playback time, reads/caches album covers from MediaStore, clears the cover cache, converts byte units and resolves audio durations.
 * 音乐工具类：格式化播放时间、从 MediaStore 快速读取/缓存专辑封面、清理封面缓存、字节单位换算与音频时长获取。
 * Main members: sArtCache, sArtworkUri, formatTime, getCachedArtwork, FastBitmapDrawable, draw, getOpacity.
 * 主要成员：sArtCache、sArtworkUri、formatTime、getCachedArtwork、FastBitmapDrawable、draw、getOpacity。
 * Key behavior: Guards shared state for multi-threaded access; Updates views or list rendering.
 * 关键行为：保护多线程访问下的共享状态；更新视图或列表渲染。
 */
public class MusicUtils {

    /**
     * bitmap options cache: used by Options; immutable constant; initialized to new BitmapFactory.Options().
     * Bitmap options 缓存：被 Options 使用；不可变常量；初始值为 new BitmapFactory.Options()。
     */
    private static final BitmapFactory.Options sBitmapOptionsCache = new BitmapFactory.Options();
    /**
     * bitmap options: used by Options; immutable constant; initialized to new BitmapFactory.Options().
     * Bitmap options：被 Options 使用；不可变常量；初始值为 new BitmapFactory.Options()。
     */
    private static final BitmapFactory.Options sBitmapOptions = new BitmapFactory.Options();
    /**
     * art cache: used by get, put; immutable constant; initialized to new HashMap<>().
     * 封面缓存：被 get、put 使用；不可变常量；初始值为 new HashMap<>()。
     */
    private static final HashMap<Long, Bitmap> sArtCache = new HashMap<>();
    /**
     * artwork URI: immutable constant.
     * 封面图 URI：不可变常量。
     */
    private static final Uri sArtworkUri = Uri
            .parse("content://media/external/audio/albumart");

    static {
        // for the cache,
        // 用于缓存，
        // 565 is faster to decode and display
        // 565 格式解码和显示更快
        // and we don't want to dither here because the image will be scaled
        // 这里不做抖动处理，因为图片之后还会被缩放
        // down later
        // （后续缩放）
        sBitmapOptionsCache.inPreferredConfig = Bitmap.Config.RGB_565;
        sBitmapOptionsCache.inDither = false;

        sBitmapOptions.inPreferredConfig = Bitmap.Config.RGB_565;
        sBitmapOptions.inDither = false;
    }

    /**
     * Formats time.
     * 格式化time。
     * @param milliSecs milli secs collection
     * @param milliSecs milli secs集合
     * @return the resulting static string
     * @return 返回static string
     */
    public static String formatTime(long milliSecs) {
        long m = milliSecs / (60 * 1000);
        long s = (milliSecs % (60 * 1000)) / 1000;
        return (m < 10 ? "0" + m : m) +
                ":" +
                (s < 10 ? "0" + s : s);
    }

    /**
     * Returns cached artwork.
     * 返回cached 封面图。
     * Notes:
     * 说明：
     * - Guards shared state for multi-threaded access.
     * - 保护多线程访问下的共享状态。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 4 conditional paths for the different states.
     * - 根据状态分为 4 个条件分支。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param artIndex art index (long)
     * @param artIndex 封面索引（long）
     * @param defaultArtwork default artwork (Bitmap)
     * @param defaultArtwork 默认封面图（Bitmap）
     * @return the resulting static bitmap
     * @return 返回static Bitmap
     */
    public static Bitmap getCachedArtwork(Context context, long artIndex,
                                          Bitmap defaultArtwork) {
        Bitmap bitmap;
        // Critical section: shared state is read and written here to avoid races
        // 临界区：此处读写共享状态，避免多线程竞争
        synchronized (sArtCache) {
            bitmap = sArtCache.get(artIndex);
        }
        if (context == null) {
            return null;
        }
        if (bitmap == null) {
            bitmap = defaultArtwork;
            int w = bitmap.getWidth();
            int h = bitmap.getHeight();
            Bitmap b = MusicUtils.getArtworkQuick(context, artIndex, w, h);
            if (b != null) {
                bitmap = b;
                // Critical section: shared state is read and written here to avoid races
                // 临界区：此处读写共享状态，避免多线程竞争
                synchronized (sArtCache) {
                    // the cache may have changed since we checked
                    // 自上次检查后缓存可能已发生变化
                    Bitmap value = sArtCache.get(artIndex);
                    if (value == null) {
                        sArtCache.put(artIndex, bitmap);
                    } else {
                        bitmap = value;
                    }
                }
            }
        }
        return bitmap;
    }

    // A really simple BitmapDrawable-like class, that doesn't do
    // 一个类似 BitmapDrawable 的简单类，不做
    // scaling, dithering or filtering.
    // 缩放、抖动或过滤。
    /*
     * private static class FastBitmapDrawable extends Drawable { private Bitmap
     * mBitmap; public FastBitmapDrawable(Bitmap b) { mBitmap = b; }
     *
     * @Override public void draw(Canvas canvas) { canvas.drawBitmap(mBitmap, 0,
     * 0, null); }
     *
     * @Override public int getOpacity() { return PixelFormat.OPAQUE; }
     *
     * @Override public void setAlpha(int alpha) { }
     *
     * @Override public void setColorFilter(ColorFilter cf) { } }
     */

    /**
     * Returns artwork quick.
     * 返回封面图 quick。
     * Notes:
     * 说明：
     * - Catches failures so the caller flow keeps running.
     * - 捕获失败，保证调用方流程继续执行。
     * - Queries MediaStore through a ContentResolver.
     * - 通过 ContentResolver 查询系统媒体库 MediaStore。
     * - Updates views or list rendering.
     * - 更新视图或列表渲染。
     * - Branches into 3 conditional paths for the different states.
     * - 根据状态分为 3 个条件分支。
     * @param context Android Context used to reach resources and services
     * @param context Android 上下文，用于访问资源与系统服务
     * @param album_id album ID (long)
     * @param album_id 专辑 ID（long）
     * @param w parameter of type int
     * @param w 类型为 int 的参数
     * @param h parameter of type int
     * @param h 类型为 int 的参数
     * @return the resulting static bitmap
     * @return 返回static Bitmap
     */
    // Get album art for specified album. This method will not try to
    // 获取指定专辑的封面图。本方法不会尝试
    // fall back to getting artwork directly from the file, nor will
    // 直接从文件回退读取封面，也不会
    // it attempt to repair the database.
    // 尝试修复数据库。
    public static Bitmap getArtworkQuick(Context context, long album_id, int w,
                                         int h) {
        // NOTE: There is in fact a 1 pixel border on the right side in the
        // 注意：右侧实际上有 1 像素的边框，在
        // ImageView
        // ImageView 中
        // used to display this drawable. Take it into account now, so we don't
        // 用于显示该 Drawable。此处需提前考虑，避免
        // have to
        // （后续）
        // scale later.
        // 之后再缩放。
        w -= 1;
        ContentResolver res = context.getContentResolver();
        Uri uri = ContentUris.withAppendedId(sArtworkUri, album_id);
        try (ParcelFileDescriptor fd = res.openFileDescriptor(uri, "r")) {
            int sampleSize = 1;
            // Compute the closest power-of-two scale factor
            // 计算最接近的 2 的幂次缩放因子
            // and pass that to sBitmapOptionsCache.inSampleSize, which will
            // 并传给 sBitmapOptionsCache.inSampleSize，从而
            // result in faster decoding and better quality
            // 获得更快的解码速度与更好的质量
            sBitmapOptionsCache.inJustDecodeBounds = true;
            assert fd != null;
            BitmapFactory.decodeFileDescriptor(fd.getFileDescriptor(),
                    null, sBitmapOptionsCache);
            int nextWidth = sBitmapOptionsCache.outWidth >> 1;
            int nextHeight = sBitmapOptionsCache.outHeight >> 1;
            while (nextWidth > w && nextHeight > h) {
                sampleSize <<= 1;
                nextWidth >>= 1;
                nextHeight >>= 1;
            }
            sBitmapOptionsCache.inSampleSize = sampleSize;
            sBitmapOptionsCache.inJustDecodeBounds = false;
            Bitmap b = BitmapFactory.decodeFileDescriptor(
                    fd.getFileDescriptor(), null, sBitmapOptionsCache);
            if (b != null) {
                // finally rescale to exactly the size we need
                // 最后缩放到所需的确切尺寸
                if (sBitmapOptionsCache.outWidth != w
                        || sBitmapOptionsCache.outHeight != h) {
                    Bitmap tmp = Bitmap.createScaledBitmap(b, w, h, true);
                    // Bitmap.createScaledBitmap() can return the same
                    // Bitmap.createScaledBitmap() 可能返回同一个
                    // bitmap
                    // 位图
                    if (tmp != b)
                        b.recycle();
                    b = tmp;
                }
            }
            return b;
        } catch (IOException ignore) {
        }
        return null;
    }


    /**
     * Get album art for specified album. You should not pass in the album id
     * 获取指定专辑的封面图，不应直接传入专辑 ID
     * for the "unknown" album here (use -1 instead) This method always returns
     * 此处为“未知”专辑预留（改用 -1）；该方法始终返回
     * the default album art icon when no album art is found.
     * 未找到专辑封面时使用的默认封面图标。
     */
    /*
     * public static Bitmap getArtwork(Context context, long song_id, long
     * album_id) { return getArtwork(context, song_id, album_id, true); }
     */

    /**
     * Get album art for specified album. You should not pass in the album id
     * 获取指定专辑的封面图，不应直接传入专辑 ID
     * for the "unknown" album here (use -1 instead)
     * 此处为“未知”专辑预留（改用 -1）
     *
     * @return the resulting static void
     * @return 返回static void
     */
    /*
     * public static Bitmap getArtwork(Context context, long song_id, long
     * album_id, boolean allowdefault) {
     *
     * // This is something that is not in the database, so get the album // art
     * directly // from the file. if (song_id >= 0) { Bitmap bm =
     * getArtworkFromFile(context, song_id, -1); if (bm != null) { return bm; }
     * else { return getArtwork(context, -1, album_id); } } else if (album_id >=
     * 0) {
     *
     * ContentResolver res = context.getContentResolver(); Uri uri =
     * ContentUris.withAppendedId(sArtworkUri, album_id); if (uri != null) {
     * InputStream in = null; try { in = res.openInputStream(uri); return
     * BitmapFactory.decodeStream(in, null, sBitmapOptions); } catch
     * (FileNotFoundException ex) { // The album art thumbnail does not actually
     * exist. Maybe // the // user deleted it, or // maybe it never existed to
     * begin with. Bitmap bm = getArtworkFromFile(context, song_id, album_id);
     * if (bm != null) { if (bm.getConfig() == null) { bm =
     * bm.copy(Bitmap.Config.RGB_565, false); if (bm == null && allowdefault) {
     * return getDefaultArtwork(context); } } } else if (allowdefault) { bm =
     * getDefaultArtwork(context); } return bm; } finally { try { if (in !=
     * null) { in.close(); } } catch (IOException ex) { } } }
     *
     * }
     *
     * return null; }
     *
     * // get album art for specified file private static final String
     * sExternalMediaUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
     * .toString(); private static Bitmap mCachedBit = null;
     *
     * private static Bitmap getArtworkFromFile(Context context, long songid,
     * long albumid) { Bitmap bm = null; byte[] art = null; String path = null;
     *
     * if (albumid < 0 && songid < 0) { throw new IllegalArgumentException(
     * "Must specify an album or a song id"); }
     *
     * try { if (songid >= 0) { Uri uri =
     * Uri.parse("content://media/external/audio/media/" + songid +
     * "/albumart"); ParcelFileDescriptor pfd = context.getContentResolver()
     * .openFileDescriptor(uri, "r"); if (pfd != null) { FileDescriptor fd =
     * pfd.getFileDescriptor(); bm = BitmapFactory.decodeFileDescriptor(fd); }
     * else { return getArtworkFromFile(context, -1, albumid); } } else if
     * (albumid >= 0) { Uri uri = ContentUris.withAppendedId(sArtworkUri,
     * albumid); ParcelFileDescriptor pfd = context.getContentResolver()
     * .openFileDescriptor(uri, "r"); if (pfd != null) { FileDescriptor fd =
     * pfd.getFileDescriptor(); bm = BitmapFactory.decodeFileDescriptor(fd); } }
     * } catch (IllegalStateException ex) { } catch (FileNotFoundException ex) {
     * } if (bm != null) { mCachedBit = bm; } return bm; }
     *
     * private static Bitmap getDefaultArtwork(Context context) {
     * BitmapFactory.Options opts = new BitmapFactory.Options();
     * opts.inPreferredConfig = Bitmap.Config.ARGB_8888; return
     * BitmapFactory.decodeStream(context.getResources()
     * .openRawResource(R.drawable.img_album_background), null, opts); }
     */
    public static void clearCache() {
        sArtCache.clear();
    }

    /**
     * Handles bytes to mb.
     * 处理bytes 转为 mb。
     * @param bytes bytes collection
     * @param bytes bytes集合
     * @return the resulting static string
     * @return 返回static string
     */
    public static String bytesToMB(long bytes) {
        float size = (float) (bytes * 1.0 / 1024 / 1024);
        String result = null;
        if (bytes >= (1024 * 1024)) {
            result = new DecimalFormat("###.00").format(size) + "MB";
        } else {
            result = new DecimalFormat("0.00").format(size) + "MB";
        }
        return result;
    }


    /**
     * Returns duration.
     * 返回时长。
     * @param filePath file path (String)
     * @param filePath 文件路径（String）
     * @return the resulting static int
     * @return 返回static int
     */
    public static int getDuration(String filePath) {
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        mmr.setDataSource(filePath);
        return Integer.parseInt(mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION));
    }
}
