package local.obsprivacy;

/** Treat the existing status strictly as sender diagnostics, never receiver confirmation. */
record SenderPresentation(String badge,String detail,int color,int background) {
    static SenderPresentation from(String sender) {
        if(sender.contains("正在输出")) return new SenderPresentation(
            "发送端已启动","到 OBS 预览确认是否收到画面",0xff9df3d4,0xff163b35);
        if(sender.contains("Windows")) return new SenderPresentation(
            "平台不支持","需要 Windows x64 和 OpenGL",0xffffd18d,0xff46351e);
        if(sender.contains("设置读取失败")) return new SenderPresentation(
            "设置读取失败","检查配置文件；直播输出未启用",0xffffb6b3,0xff452a2a);
        if(sender.contains("未启动")) return new SenderPresentation(
            "发送端未启动","检查 OpenGL 与显卡后重启游戏",0xffffb6b3,0xff452a2a);
        return new SenderPresentation("等待游戏世界","进入世界后自动启动 Spout2",0xffc4d7ef,0xff243449);
    }
}
