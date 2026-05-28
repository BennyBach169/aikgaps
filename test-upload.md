# My Spring Boot + React Project Notes

## Backend Architecture

I'm building a REST API with Spring Boot. Currently all my endpoints return the JPA entity directly, which sometimes causes lazy loading exceptions when Jackson tries to serialize Hibernate proxies.

My controller looks like this:
```java
@GetMapping("/api/users/{id}")
public User getUser(@PathVariable Long id) {
    return userRepository.findById(id).orElseThrow();
}
```

## Authentication

Using Spring Security with JWT tokens. I store the token in localStorage on the frontend and send it as a Bearer header. Not sure if localStorage is the best choice vs cookies.

## Database Queries

I have a dashboard page that shows a list of projects, and for each project I load its tasks:
```java
List<Project> projects = projectRepository.findAll();
for (Project p : projects) {
    List<Task> tasks = taskRepository.findByProjectId(p.getId());
    p.setTasks(tasks);
}
```
This works but feels slow when there are many projects.

## Frontend State

I'm using React Context for everything — auth state, user preferences, project list, task list, notifications. It all lives in one big AppContext provider. When anything changes the whole app re-renders.

## Deployment

Planning to deploy the backend as a single JAR on a VPS. The database is PostgreSQL running on the same machine. No Redis or caching layer yet.

## Error Handling

Right now if something fails in the backend I just let Spring return a 500 with the stack trace. The frontend shows "Something went wrong" for any error.

## API Design

Some of my endpoints:
- GET /api/getAllProjects
- POST /api/createProject
- GET /api/getTasksByProject?projectId=5
- POST /api/deleteTask
