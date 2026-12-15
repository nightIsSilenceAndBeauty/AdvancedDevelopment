# Запуск в Minikube

В кластере четыре пода: Users, Messages и отдельный PostgreSQL для каждого сервиса.

Запустите Docker Desktop и выполните из папки `twitter`:

```powershell
minikube start -p twitter-k8s
kubectl --context twitter-k8s apply -f k8s/namespace-twitter.yaml
kubectl --context twitter-k8s apply -f k8s
kubectl --context twitter-k8s -n ingress-nginx port-forward service/ingress-nginx-controller 8888:80
```

Откройте [страницу входа](http://localhost:8888/login.html)
