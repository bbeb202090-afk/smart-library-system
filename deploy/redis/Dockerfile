# 可选缓存镜像：缓存数据可由业务库重建，因此关闭 RDB 与 AOF 持久化
FROM redis:7-alpine
CMD ["redis-server", "--save", "", "--appendonly", "no"]
