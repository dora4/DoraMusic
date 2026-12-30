/**
 * File: DownloadEvent.java
 * 文件：DownloadEvent.java
 * Package: site.doramusic.app.event
 * 包名：site.doramusic.app.event
 * Responsibility: Download state change event carrying task and state so subscribers refresh progress and completion.
 * 职责：下载状态变更事件：携带任务与状态，供订阅方刷新下载进度与完成态。
 * Role: Event definition
 * 角色：事件定义
 * Comments: English is the primary comment language; every English comment line is followed by its Simplified Chinese translation.
 * 说明：注释以英文为主，每行英文注释下方均附简体中文对照翻译。
 */
package site.doramusic.app.event;

/**
 * DownloadEvent — Event definition.
 * DownloadEvent — 事件定义。
 * Download state change event carrying task and state so subscribers refresh progress and completion.
 * 下载状态变更事件：携带任务与状态，供订阅方刷新下载进度与完成态。
 * Main members: DownloadEvent.
 * 主要成员：DownloadEvent。
 */
public class DownloadEvent {

    /**
     * Holds the current message.
     * 保存当前的消息。
     */
    public String message;

    /**
     * Creates a new DownloadEvent instance.
     * 创建新的 DownloadEvent 实例。
     * @param message message text or object
     * @param message 消息文本或对象
     */
    public DownloadEvent(String message){
        this.message = message;
    }
}
