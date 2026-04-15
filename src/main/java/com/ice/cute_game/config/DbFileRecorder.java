package com.ice.cute_game.config;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.FileUploadRecord;
import com.ice.cute_game.mapper.FileUploadRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.recorder.FileRecorder;
import org.dromara.x.file.storage.core.upload.FilePartInfo;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class DbFileRecorder extends ServiceImpl<FileUploadRecordMapper, FileUploadRecord> implements FileRecorder {

    @Override
    public boolean save(FileInfo fileInfo) {
        try {
            FileUploadRecord record = convertToRecord(fileInfo);
            if (record.getId() == null || record.getId().isEmpty()) {
                record.setId(String.valueOf(System.currentTimeMillis()));
            }
            return this.save(record);
        } catch (Exception e) {
            log.warn("保存文件记录失败，不影响上传结果: {}", e.getMessage());
            return true;
        }
    }

    @Override
    public void update(FileInfo fileInfo) {
        try {
            FileUploadRecord record = convertToRecord(fileInfo);
            this.lambdaUpdate()
                    .eq(FileUploadRecord::getUrl, fileInfo.getUrl())
                    .update(record);
        } catch (Exception e) {
            log.warn("更新文件记录失败: {}", e.getMessage());
        }
    }

    @Override
    public FileInfo getByUrl(String url) {
        try {
            FileUploadRecord record = this.lambdaQuery()
                    .eq(FileUploadRecord::getUrl, url)
                    .one();
            if (record == null) return null;
            return convertToFileInfo(record);
        } catch (Exception e) {
            log.warn("查询文件记录失败: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public boolean delete(String url) {
        try {
            return this.lambdaUpdate()
                    .eq(FileUploadRecord::getUrl, url)
                    .remove();
        } catch (Exception e) {
            log.warn("删除文件记录失败: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void saveFilePart(FilePartInfo filePartInfo) {
    }

    @Override
    public void deleteFilePartByUploadId(String uploadId) {
    }

    private FileUploadRecord convertToRecord(FileInfo fi) {
        FileUploadRecord r = new FileUploadRecord();
        r.setId(fi.getId());
        r.setUrl(fi.getUrl());
        r.setSize(fi.getSize());
        r.setFilename(fi.getFilename());
        r.setOriginalFilename(fi.getOriginalFilename());
        r.setBasePath(fi.getBasePath());
        r.setPath(fi.getPath());
        r.setExt(fi.getExt());
        r.setContentType(fi.getContentType());
        r.setPlatform(fi.getPlatform());
        r.setThUrl(fi.getThUrl());
        r.setThFilename(fi.getThFilename());
        r.setThSize(fi.getThSize());
        r.setThContentType(fi.getThContentType());
        r.setObjectId(fi.getObjectId());
        r.setObjectType(fi.getObjectType());
        r.setUploadId(fi.getUploadId());
        r.setUploadStatus(fi.getUploadStatus());
        if (fi.getCreateTime() != null) {
            r.setCreateTime(new java.sql.Timestamp(fi.getCreateTime().getTime()).toLocalDateTime());
        }
        return r;
    }

    private FileInfo convertToFileInfo(FileUploadRecord r) {
        FileInfo fi = new FileInfo();
        fi.setId(r.getId());
        fi.setUrl(r.getUrl());
        fi.setSize(r.getSize());
        fi.setFilename(r.getFilename());
        fi.setOriginalFilename(r.getOriginalFilename());
        fi.setBasePath(r.getBasePath());
        fi.setPath(r.getPath());
        fi.setExt(r.getExt());
        fi.setContentType(r.getContentType());
        fi.setPlatform(r.getPlatform());
        fi.setThUrl(r.getThUrl());
        fi.setThFilename(r.getThFilename());
        fi.setThSize(r.getThSize());
        fi.setThContentType(r.getThContentType());
        fi.setObjectId(r.getObjectId());
        fi.setObjectType(r.getObjectType());
        fi.setUploadId(r.getUploadId());
        fi.setUploadStatus(r.getUploadStatus());
        if (r.getCreateTime() != null) {
            fi.setCreateTime(java.util.Date.from(r.getCreateTime().atZone(java.time.ZoneId.systemDefault()).toInstant()));
        }
        return fi;
    }
}
