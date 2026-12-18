package com.sweepcore.cleaner;

interface ISweepShellService {
    String execShell(String command);
    List<String> listDirectory(String path);
    void destroy();
}
