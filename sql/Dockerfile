# 数据库镜像：把初始化脚本随镜像交付，无需在宿主机挂载 init.sql
FROM mysql:8.4
COPY init.sql /docker-entrypoint-initdb.d/10-library.sql
EXPOSE 3306
