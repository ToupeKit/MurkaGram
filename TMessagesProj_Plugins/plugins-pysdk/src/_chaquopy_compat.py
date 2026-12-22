# This is the source code of the exteraGram plugins SDK.
#
# We do not and cannot prevent the use of our code,
# but be respectful and credit the original author.
#
# Copyright @exteraGram, 2022-2026
#
# Licensed under the GNU GPL v. 3 or later, with the additional terms
# in ADDITIONAL_TERMS.md at the root of the repository.

# MurkaGram: exteraGram ships its own fork of Chaquopy where the getters and setters of Java objects can be used as
# properties (`plugin.id`, `ExteraConfig.pluginsSafeMode`). MurkaGram uses the official Chaquopy without this feature, so it
# is added here. Only names that Java does not have are resolved this way: a field or a method always wins.

from java import jclass

_JavaObject = jclass("java.lang.Object")
_JavaClass = type(_JavaObject)
_MARK = "_murka_property_access"
_Class = jclass("java.lang.Class")
_Reflection = jclass("com.exteragram.messenger.plugins.utils.ChaquopyReflection")

# Chaquopy adds a Java member to the Python class only when these methods look it up. object.__getattribute__ and
# type.__getattribute__ would see only the members that were already used. A direct call does not get back to __getattr__.
_object_lookup = _JavaObject.__getattribute__
_class_lookup = _JavaClass.__getattribute__


def _accessor_names(name):
    capitalized = name[0].upper() + name[1:]
    # a Kotlin property `isEnabled` has the getter `isEnabled()`, it is found as a method; `enabled` -> `isEnabled()`
    return "get" + capitalized, "is" + capitalized


def _missing(owner, name):
    return AttributeError(f"'{owner}' object has no attribute '{name}'")


def _object_getattr(self, name):
    if not name.startswith("_"):
        for accessor in _accessor_names(name):
            try:
                method = _object_lookup(self, accessor)
            except AttributeError:
                continue
            try:
                return method()
            except (NotImplementedError, TypeError):
                continue  # needs arguments, not a getter
    raise _missing(type(self).__name__, name)


def _class_getattr(cls, name):
    if not name.startswith("_"):
        for accessor in _accessor_names(name):
            try:
                method = _class_lookup(cls, accessor)
            except AttributeError:
                continue
            try:
                return method()
            except (AttributeError, NotImplementedError, TypeError):
                continue  # not static or needs arguments
    raise _missing(cls.__name__, name)


def _make_setattr(original):
    def _object_setattr(self, name, value):
        try:
            original(self, name, value)
        except AttributeError:
            if name.startswith("_"):
                raise
            try:
                setter = _object_lookup(self, "set" + name[0].upper() + name[1:])
            except AttributeError:
                setter = None
            if setter is None:
                raise
            setter(value)

    return _object_setattr


def _add_default_methods(cls):
    # default methods of interfaces, see ChaquopyReflection.java
    if type(cls) is not _JavaClass:
        return  # Python classes made with dynamic_proxy
    try:
        _Reflection.addDefaultMethods(_Class(instance=vars(cls)["_chaquopy_j_klass"]))
    except Exception:
        pass  # the class works as in the original Chaquopy


def _make_class_init(original):
    def _class_init(cls, *args, **kwargs):
        original(cls, *args, **kwargs)
        _add_default_methods(cls)

    return _class_init


def _known_classes(cls):
    for child in type.__subclasses__(cls):
        yield child
        yield from _known_classes(child)


def install():
    if getattr(_JavaObject, _MARK, False):
        return
    type.__setattr__(_JavaClass, "__init__", _make_class_init(_JavaClass.__init__))
    for cls in set(_known_classes(_JavaObject)):
        _add_default_methods(cls)
    if "__getattr__" not in vars(_JavaObject):
        type.__setattr__(_JavaObject, "__getattr__", _object_getattr)
    if "__getattr__" not in vars(_JavaClass):
        type.__setattr__(_JavaClass, "__getattr__", _class_getattr)
    type.__setattr__(_JavaObject, "__setattr__", _make_setattr(_JavaObject.__setattr__))
    type.__setattr__(_JavaObject, _MARK, True)
