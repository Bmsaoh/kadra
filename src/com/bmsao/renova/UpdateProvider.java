package com.bmsao.renova;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Serve somente o APK de atualizacao baixado para o cache interno,
 * para o instalador do sistema ler via content://. Provider fechado
 * (exported=false no manifesto) com grant de leitura escopado a
 * este unico caminho; qualquer outro caminho e recusado.
 */
public class UpdateProvider extends ContentProvider {

    public static final String FILE_NAME = "renova-update.apk";
    public static final String MIME =
            "application/vnd.android.package-archive";

    @Override
    public boolean onCreate() {
        return true;
    }

    private File updateFile(Uri uri) throws FileNotFoundException {
        if (uri == null || !("/" + FILE_NAME).equals(uri.getPath()))
            throw new FileNotFoundException("caminho nao permitido");
        try {
            File cache = getContext().getCacheDir().getCanonicalFile();
            File file = new File(cache, FILE_NAME).getCanonicalFile();
            // Sem traversal: o arquivo tem de ficar dentro do cache.
            if (!cache.equals(file.getParentFile()))
                throw new FileNotFoundException("caminho nao permitido");
            return file;
        } catch (java.io.IOException e) {
            throw new FileNotFoundException("cache indisponivel");
        }
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode)
            throws FileNotFoundException {
        if (!"r".equals(mode))
            throw new FileNotFoundException("somente leitura");
        File file = updateFile(uri);
        if (!file.isFile())
            throw new FileNotFoundException("atualizacao nao baixada");
        return ParcelFileDescriptor.open(file,
                ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        return uri != null && ("/" + FILE_NAME).equals(uri.getPath())
                ? MIME : null;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection,
                      String[] selectionArgs) {
        return 0;
    }
}
