# Security & Authenticity Policy / 安全与防伪说明

## English

### Official Distribution & Verification

This repository is archived and no longer actively maintained. Official historical builds of **BorderlessVRR** are published exclusively through:

- GitHub Releases: https://github.com/Speechlessmanbilibili/BorderlessVRR/releases

Starting from `v1.0.1`, every official release is built automatically by this repository's GitHub Actions workflow and includes both a `SHA256SUMS.txt` checksum file and signed GitHub Build Provenance Attestations.

To verify that a downloaded JAR is an authentic official build:

```bash
# Verify SHA-256 checksum against SHA256SUMS.txt
sha256sum -c SHA256SUMS.txt

# Verify GitHub Build Provenance Attestation (requires gh)
gh attestation verify borderlessvrr-26.3-<version>-<loader>.jar --repo Speechlessmanbilibili/BorderlessVRR
```

### Reporting Security Issues or Impersonation

Because this repository is archived read-only, active development and issue tracking are closed. If you discover a malicious repack or impersonated distribution claiming to be official BorderlessVRR, please warn users using the verification commands above or contact the repository owner via GitHub profile channels (https://github.com/Speechlessmanbilibili).

---

## 简体中文

### 官方发布渠道与防伪校验

本仓库现已转为只读归档、不再积极维护。**BorderlessVRR** 的官方历史构建产物仅通过以下渠道发布：

- GitHub Releases：https://github.com/Speechlessmanbilibili/BorderlessVRR/releases

自 `v1.0.1` 起，每次官方发版均由本仓库的 GitHub Actions 自动构建，同时附带 `SHA256SUMS.txt` 校验文件与 GitHub 官方签发的构建来源证明。

可通过以下命令核验下载的 JAR 是否为本仓库官方原版构建：

```bash
# 依据 SHA256SUMS.txt 校验 SHA-256 哈希
sha256sum -c SHA256SUMS.txt

# 校验 GitHub 构建来源证明（需安装 gh）
gh attestation verify borderlessvrr-26.3-<version>-<loader>.jar --repo Speechlessmanbilibili/BorderlessVRR
```

### 假冒分发与安全提示

由于本仓库已只读归档，Issues 与日常维护入口均已关闭。如遇到疑似恶意二次打包或冒充官方 BorderlessVRR 的第三方分发渠道，请以上述哈希与构建来源证明校验结果为准，并可通过仓库作者 GitHub 主页渠道（https://github.com/Speechlessmanbilibili）联系反馈。
